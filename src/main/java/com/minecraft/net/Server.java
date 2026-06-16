package com.minecraft.net;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.entity.SpawnManager;
import com.minecraft.item.ClickType;
import com.minecraft.item.Combat;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.block.Block;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.Chunk;
import com.minecraft.world.Dimension;
import com.minecraft.world.WeatherState;
import com.minecraft.world.World;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Authoritative headless game server. Owns the single Overworld instance and
 * runs the 20 TPS simulation; clients only ever send <em>requests</em> (move,
 * dig, place, chat, attack) and receive authoritative results. All world and
 * entity state is mutated solely on the tick thread — the accept thread and the
 * per-client reader threads merely hand work across via concurrent queues.
 *
 * <p>Networking is split from logic: {@link #tick()} advances one server tick
 * with no socket dependency, and {@link #bind(int)}/{@link #run()} layer the
 * TCP transport on top, so the core can be driven directly from tests.</p>
 */
public final class Server {

    private static final int TICKS_PER_SECOND = 20;
    private static final long NANOS_PER_TICK = 1_000_000_000L / TICKS_PER_SECOND;
    /** Chunks streamed around each player. */
    private static final int DEFAULT_VIEW_CHUNKS = 6;
    /** New chunks generated per player per tick (matches the singleplayer budget). */
    private static final int GEN_BUDGET = 4;
    /** Chunk sends capped per client per tick so a join doesn't stall the loop. */
    private static final int CHUNK_SEND_BUDGET = 8;
    /** Broadcast world time once a second rather than every tick. */
    private static final int TIME_SYNC_INTERVAL = 20;
    /** Reject skins larger than this; a valid 64x64 RGBA PNG is well under 8 KB. */
    private static final int MAX_SKIN_BYTES = 16 * 1024;
    private static final double SPAWN_X = 8.5;
    private static final double SPAWN_Z = 8.5;

    private final World world;
    private final SpawnManager spawnManager;
    private final int viewChunks;
    private final double viewDistance;

    private final List<ServerPlayer> players = new ArrayList<>();
    private final ConcurrentLinkedQueue<PendingLogin> pendingLogins = new ConcurrentLinkedQueue<>();
    /** Stable network ids for live mobs (identity-keyed, tick-thread only). */
    private final Map<Mob, Integer> mobIds = new IdentityHashMap<>();
    private final Map<Integer, Mob> mobsById = new java.util.HashMap<>();

    private int nextEntityId = 1;
    private double spawnY;
    /** Last weather state broadcast, so a change triggers a fresh sync. */
    private WeatherState lastWeatherState;

    private volatile boolean running;
    private ServerSocket serverSocket;
    private Thread acceptThread;

    public Server(long seed) {
        this(new World(seed, Dimension.OVERWORLD), seed, DEFAULT_VIEW_CHUNKS);
    }

    public Server(World world, long seed, int viewChunks) {
        this.world = world;
        this.viewChunks = viewChunks;
        this.viewDistance = (viewChunks + 1) * 16.0;
        this.spawnManager = new SpawnManager(seed);
        // Generate the spawn column up front so the first join has ground.
        world.generateAround(SPAWN_X, SPAWN_Z, viewChunks, Integer.MAX_VALUE);
        int ground = world.topSolidY((int) SPAWN_X, (int) SPAWN_Z);
        this.spawnY = ground < 0 ? 80 : ground + 1.0;
    }

    public World world() {
        return world;
    }

    public int playerCount() {
        return players.size();
    }

    // ---- transport ------------------------------------------------------

    /** Binds the listening socket (port 0 picks an ephemeral port). */
    public void bind(int port) throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        acceptThread = new Thread(this::acceptLoop, "mc-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    public int port() {
        return serverSocket == null ? -1 : serverSocket.getLocalPort();
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                socket.setTcpNoDelay(true);
                Connection connection = new Connection(socket);
                // The first packet must be the login; everything else waits
                // until the tick thread has set the player up.
                Packet first = connection.receive();
                if (first instanceof Packets.LoginRequest login) {
                    pendingLogins.add(new PendingLogin(connection, login.username()));
                } else {
                    connection.send(new Packets.Disconnect("Expected login"));
                    connection.close();
                }
            } catch (IOException e) {
                if (running) {
                    // Transient accept error; keep listening.
                    continue;
                }
                return; // socket closed during shutdown
            }
        }
    }

    /** Runs the blocking tick loop until {@link #stop()} (used by the CLI). */
    public void run() {
        running = true;
        long lastTick = System.nanoTime();
        long accumulator = 0;
        while (running) {
            long now = System.nanoTime();
            accumulator += now - lastTick;
            lastTick = now;
            boolean ticked = false;
            while (accumulator >= NANOS_PER_TICK) {
                tick();
                accumulator -= NANOS_PER_TICK;
                ticked = true;
            }
            if (!ticked) {
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    public void stop() {
        running = false;
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
                // best effort
            }
        }
        for (ServerPlayer sp : players) {
            sp.send(new Packets.Disconnect("Server closing"));
            sp.connection.close();
        }
    }

    // ---- one tick -------------------------------------------------------

    /** Advances the whole server by one tick. Safe to call directly in tests. */
    public void tick() {
        integrateLogins();
        drainInbound();

        world.advanceTime();
        for (ServerPlayer sp : players) {
            world.generateAround(sp.player.x, sp.player.z, viewChunks, GEN_BUDGET);
        }
        world.tickWeather(playerEntities(), true);
        world.tickFurnaces();
        if (world.time() % 2 == 0) {
            world.tickRedstone();
        }
        if (!players.isEmpty()) {
            spawnManager.tick(world, players.get(0).player);
        }
        world.tickEntities(playerEntities());
        world.tickVillages(playerEntities());

        reapDisconnected();
        syncChunks();
        syncEntities();
        syncHealthAndTime();
        syncWeather();
    }

    /** Broadcasts the weather whenever its state changes. */
    private void syncWeather() {
        if (world.weatherState() != lastWeatherState) {
            lastWeatherState = world.weatherState();
            broadcastWeather();
        }
    }

    private void broadcastWeather() {
        Packets.Weather packet = new Packets.Weather(world.weatherState().ordinal(),
                world.weatherDuration(), world.rainStrength(), world.thunderStrength());
        for (ServerPlayer sp : players) {
            sp.send(packet);
        }
    }

    private List<Player> playerEntities() {
        List<Player> list = new ArrayList<>(players.size());
        for (ServerPlayer sp : players) {
            list.add(sp.player);
        }
        return list;
    }

    private void integrateLogins() {
        PendingLogin pending;
        while ((pending = pendingLogins.poll()) != null) {
            Player player = new Player(world);
            player.setPosition(SPAWN_X, spawnY, SPAWN_Z);
            int id = nextEntityId++;
            ServerPlayer sp = new ServerPlayer(id, pending.name, pending.connection, player);

            sp.send(new Packets.LoginSuccess(id, world.seed, world.dimension.name(),
                    world.time(), SPAWN_X, spawnY, SPAWN_Z, 0f, 0f, player.health));
            sp.send(new Packets.Weather(world.weatherState().ordinal(),
                    world.weatherDuration(), world.rainStrength(), world.thunderStrength()));
            seedStarterKit(sp.inv);
            sp.send(new Packets.InventoryFull(0, sp.inv.snapshot()));
            players.add(sp);
            startReader(sp);
            broadcastChat(pending.name + " joined the game");
            System.out.println("[server] " + pending.name + " connected (id " + id + ", "
                    + players.size() + " online)");
        }
    }

    private void startReader(ServerPlayer sp) {
        Thread reader = new Thread(() -> {
            try {
                while (sp.alive) {
                    sp.inbound.add(sp.connection.receive());
                }
            } catch (IOException e) {
                sp.alive = false;
            }
        }, "mc-client-" + sp.entityId);
        reader.setDaemon(true);
        reader.start();
    }

    private void drainInbound() {
        for (ServerPlayer sp : players) {
            Packet packet;
            while ((packet = sp.inbound.poll()) != null) {
                handle(sp, packet);
            }
        }
    }

    private void handle(ServerPlayer sp, Packet packet) {
        if (packet instanceof Packets.PlayerMove move) {
            // Trust the client's predicted position (server-authoritative health
            // still gates damage). Reject obvious garbage.
            if (isFinite(move.x()) && isFinite(move.y()) && isFinite(move.z())) {
                sp.player.x = move.x();
                sp.player.y = move.y();
                sp.player.z = move.z();
                sp.player.yaw = move.yaw();
                sp.player.pitch = move.pitch();
                sp.player.onGround = move.onGround();
            }
        } else if (packet instanceof Packets.BlockBreak dig) {
            handleBreak(sp, dig);
        } else if (packet instanceof Packets.BlockPlace place) {
            handlePlace(sp, place);
        } else if (packet instanceof Packets.Attack attack) {
            Mob target = mobsById.get(attack.targetId());
            if (target != null && target.health > 0 && within(sp.player, target.x, target.z, 6)) {
                target.hurt(Combat.attackDamage(ItemStack.empty()), sp.player.x, sp.player.z);
            }
        } else if (packet instanceof Packets.SlotClick click) {
            handleSlotClick(sp, click);
        } else if (packet instanceof Packets.DropItem drop) {
            handleDrop(sp, drop);
        } else if (packet instanceof Packets.HeldItem held) {
            handleHeld(sp, held);
        } else if (packet instanceof Packets.Skin skin) {
            handleSkin(sp, skin);
        } else if (packet instanceof Packets.Chat chat) {
            String message = chat.message();
            if (message.startsWith("/")) {
                handleCommand(sp, message);
            } else {
                broadcastChat(sp.name + " " + message);
            }
        }
    }

    // ---- inventory (Feature 2) -----------------------------------------

    /** A modest starter kit so a joining player has items to move around. */
    private static void seedStarterKit(ServerInventory inv) {
        inv.add(BlockRegistry.COBBLESTONE, 64);
        inv.add(BlockRegistry.PLANKS, 32);
        inv.add(BlockRegistry.LOG, 16);
        inv.add(ItemRegistry.IRON_INGOT, 8);
        inv.add(BlockRegistry.GLOWSTONE, 8);
    }

    /**
     * Applies an authoritative slot click and pushes the changed slots and the
     * new cursor back to the player.
     */
    private void handleSlotClick(ServerPlayer sp, Packets.SlotClick click) {
        if (click.windowId() != 0) {
            return; // only the player inventory window is server-authoritative here
        }
        for (int slot : sp.inv.applyClick(click.slotIndex(), click.button(),
                ClickType.byId(click.clickType()), click.cursor())) {
            sp.send(new Packets.SlotUpdate(0, slot, sp.inv.get(slot)));
        }
        sp.send(new Packets.CursorItem(sp.inv.cursor()));
    }

    /** Drops the cursor (whole stack or one item); the slot store is untouched. */
    private void handleDrop(ServerPlayer sp, Packets.DropItem drop) {
        ItemStack cursor = sp.inv.cursor();
        if (cursor.isEmpty()) {
            return;
        }
        if (drop.fullStack()) {
            sp.inv.setCursor(ItemStack.empty());
        } else {
            cursor.shrink(1);
            if (cursor.isEmpty()) {
                sp.inv.setCursor(ItemStack.empty());
            }
        }
        sp.send(new Packets.CursorItem(sp.inv.cursor()));
    }

    /**
     * Stores a player's skin and rebroadcasts it to everyone who already sees
     * that avatar. An oversized skin (a corrupt or malicious client) closes the
     * connection rather than being forwarded.
     */
    private void handleSkin(ServerPlayer sp, Packets.Skin skin) {
        if (skin.pngBytes().length > MAX_SKIN_BYTES) {
            System.out.println("[server] " + sp.name + " sent an oversized skin ("
                    + skin.pngBytes().length + " bytes); disconnecting.");
            sp.send(new Packets.Disconnect("Skin too large"));
            sp.alive = false;
            return;
        }
        sp.skinBytes = skin.pngBytes();
        sp.slim = skin.slimModel();
        Packets.Skin out = new Packets.Skin(sp.name, sp.slim, sp.skinBytes);
        for (ServerPlayer viewer : players) {
            if (viewer != sp && viewer.knownEntities.contains(sp.entityId)) {
                viewer.send(out);
            }
        }
    }

    /** Records the player's held slot/item and tells nearby viewers. */
    private void handleHeld(ServerPlayer sp, Packets.HeldItem held) {
        sp.heldSlot = held.slot();
        sp.heldItem = held.item();
        for (ServerPlayer viewer : players) {
            if (viewer != sp && viewer.knownEntities.contains(sp.entityId)) {
                viewer.send(new Packets.EntityHeld(sp.entityId, sp.heldSlot, sp.heldItem));
            }
        }
    }

    /** Server-side slash commands. Currently {@code /weather} and {@code /time}. */
    private void handleCommand(ServerPlayer sp, String message) {
        String[] parts = message.substring(1).trim().split("\\s+");
        String cmd = parts.length > 0 ? parts[0].toLowerCase() : "";
        switch (cmd) {
            case "weather" -> {
                WeatherState state = parts.length > 1 ? parseWeather(parts[1]) : null;
                if (state == null) {
                    sp.send(new Packets.Chat("Usage: /weather <clear|rain|thunder>"));
                    return;
                }
                world.setWeather(state);
                broadcastWeather();
                lastWeatherState = state;
                broadcastChat("Weather set to " + state.name().toLowerCase());
            }
            case "time" -> {
                Long target = parts.length > 1 ? parseTime(parts[1]) : null;
                if (target == null) {
                    sp.send(new Packets.Chat("Usage: /time <day|night|sunrise|sunset>"));
                    return;
                }
                world.setTime(target);
                Packets.Time timePacket = new Packets.Time(world.time());
                for (ServerPlayer other : players) {
                    other.send(timePacket);
                }
                broadcastChat("Time set to " + parts[1].toLowerCase());
            }
            default -> sp.send(new Packets.Chat("Unknown command: " + cmd));
        }
    }

    private static WeatherState parseWeather(String name) {
        return switch (name.toLowerCase()) {
            case "clear", "sun", "sunny" -> WeatherState.CLEAR;
            case "rain", "rainy" -> WeatherState.RAIN;
            case "thunder", "storm" -> WeatherState.THUNDER;
            default -> null;
        };
    }

    private static Long parseTime(String name) {
        return switch (name.toLowerCase()) {
            case "day" -> 1000L;
            case "night" -> 13000L;
            case "sunrise" -> 23000L;
            case "sunset" -> 12000L;
            default -> null;
        };
    }

    private void handleBreak(ServerPlayer sp, Packets.BlockBreak dig) {
        if (dig.y() < 0 || dig.y() >= Chunk.HEIGHT) {
            return;
        }
        Block block = world.getBlock(dig.x(), dig.y(), dig.z());
        if (block.id == BlockRegistry.AIR || block.unbreakable()) {
            return;
        }
        if (!within(sp.player, dig.x() + 0.5, dig.z() + 0.5, 7)) {
            return;
        }
        world.setBlock(dig.x(), dig.y(), dig.z(), BlockRegistry.AIR);
        if (block.id == BlockRegistry.FURNACE || block.id == BlockRegistry.FURNACE_LIT) {
            world.removeFurnace(dig.x(), dig.y(), dig.z());
        }
        broadcastBlock(dig.x(), dig.y(), dig.z(), BlockRegistry.AIR, 0);
    }

    private void handlePlace(ServerPlayer sp, Packets.BlockPlace place) {
        if (place.y() < 0 || place.y() >= Chunk.HEIGHT || !isPlaceableBlock(place.blockId())) {
            return;
        }
        int existing = world.getBlockId(place.x(), place.y(), place.z());
        boolean replaceable = existing == BlockRegistry.AIR || BlockRegistry.get(existing).liquid;
        if (!replaceable || !within(sp.player, place.x() + 0.5, place.z() + 0.5, 7)) {
            return;
        }
        world.setBlock(place.x(), place.y(), place.z(), place.blockId());
        broadcastBlock(place.x(), place.y(), place.z(), place.blockId(), 0);
    }

    private static boolean isPlaceableBlock(int id) {
        return id > BlockRegistry.AIR && id < 256;
    }

    // ---- streaming ------------------------------------------------------

    private void reapDisconnected() {
        Iterator<ServerPlayer> it = players.iterator();
        while (it.hasNext()) {
            ServerPlayer sp = it.next();
            if (!sp.alive) {
                it.remove();
                sp.connection.close();
                // Tell everyone else this avatar is gone.
                for (ServerPlayer other : players) {
                    if (other.knownEntities.remove(sp.entityId)) {
                        other.send(new Packets.EntityDestroy(sp.entityId));
                    }
                }
                broadcastChat(sp.name + " left the game");
                System.out.println("[server] " + sp.name + " disconnected ("
                        + players.size() + " online)");
            }
        }
    }

    private void syncChunks() {
        for (ServerPlayer sp : players) {
            int centerX = (int) Math.floor(sp.player.x) >> 4;
            int centerZ = (int) Math.floor(sp.player.z) >> 4;

            int sent = 0;
            for (int radius = 0; radius <= viewChunks && sent < CHUNK_SEND_BUDGET; radius++) {
                for (int dx = -radius; dx <= radius && sent < CHUNK_SEND_BUDGET; dx++) {
                    for (int dz = -radius; dz <= radius && sent < CHUNK_SEND_BUDGET; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                            continue; // only the ring at this radius
                        }
                        int cx = centerX + dx;
                        int cz = centerZ + dz;
                        long key = World.chunkKey(cx, cz);
                        if (sp.sentChunks.contains(key)) {
                            continue;
                        }
                        Chunk chunk = world.getChunk(cx, cz);
                        if (chunk == null) {
                            continue; // not generated yet; next tick
                        }
                        sp.send(new Packets.ChunkData(cx, cz,
                                chunk.blockArray().clone(), chunk.metadataArray().clone()));
                        sp.sentChunks.add(key);
                        sent++;
                    }
                }
            }

            // Drop chunks that fell well outside the view.
            int dropDistance = viewChunks + 2;
            Iterator<Long> chunkIt = sp.sentChunks.iterator();
            while (chunkIt.hasNext()) {
                long key = chunkIt.next();
                int cx = (int) (key & 0xFFFFFFFFL);
                int cz = (int) (key >> 32);
                if (Math.max(Math.abs(cx - centerX), Math.abs(cz - centerZ)) > dropDistance) {
                    sp.send(new Packets.ChunkUnload(cx, cz));
                    chunkIt.remove();
                }
            }
        }
    }

    private void syncEntities() {
        reconcileMobIds();
        for (ServerPlayer viewer : players) {
            // Other players.
            for (ServerPlayer other : players) {
                if (other == viewer) {
                    continue;
                }
                boolean inRange = within(viewer.player, other.player.x, other.player.z, viewDistance);
                if (inRange) {
                    if (viewer.knownEntities.add(other.entityId)) {
                        viewer.send(new Packets.SpawnPlayer(other.entityId, other.name,
                                other.player.x, other.player.y, other.player.z,
                                other.player.yaw, other.player.pitch));
                        viewer.send(new Packets.EntityHeld(other.entityId, other.heldSlot,
                                other.heldItem));
                        if (other.skinBytes != null) {
                            viewer.send(new Packets.Skin(other.name, other.slim, other.skinBytes));
                        }
                    } else {
                        viewer.send(new Packets.EntityMove(other.entityId,
                                other.player.x, other.player.y, other.player.z,
                                other.player.yaw, other.player.yaw, other.player.pitch));
                    }
                } else if (viewer.knownEntities.remove(other.entityId)) {
                    viewer.send(new Packets.EntityDestroy(other.entityId));
                }
            }
            // Mobs.
            for (Map.Entry<Mob, Integer> entry : mobIds.entrySet()) {
                Mob mob = entry.getKey();
                int id = entry.getValue();
                boolean inRange = within(viewer.player, mob.x, mob.z, viewDistance);
                if (inRange) {
                    if (viewer.knownEntities.add(id)) {
                        MobType type = MobType.of(mob);
                        if (type != null) {
                            viewer.send(new Packets.SpawnMob(id, type.ordinal(),
                                    mob.x, mob.y, mob.z, mob.yaw));
                        }
                    } else {
                        viewer.send(new Packets.EntityMove(id, mob.x, mob.y, mob.z,
                                mob.yaw, mob.headYaw, mob.headPitch));
                    }
                } else if (viewer.knownEntities.remove(id)) {
                    viewer.send(new Packets.EntityDestroy(id));
                }
            }
        }
    }

    /** Assigns ids to fresh mobs and destroys ones that have left the world. */
    private void reconcileMobIds() {
        for (Mob mob : world.mobs()) {
            if (MobType.of(mob) == null) {
                continue; // not a network-mapped mob
            }
            if (!mobIds.containsKey(mob)) {
                int id = nextEntityId++;
                mobIds.put(mob, id);
                mobsById.put(id, mob);
            }
        }
        java.util.Set<Mob> live = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        live.addAll(world.mobs());
        Iterator<Map.Entry<Mob, Integer>> it = mobIds.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Mob, Integer> entry = it.next();
            if (!live.contains(entry.getKey())) {
                int id = entry.getValue();
                it.remove();
                mobsById.remove(id);
                for (ServerPlayer sp : players) {
                    if (sp.knownEntities.remove(id)) {
                        sp.send(new Packets.EntityDestroy(id));
                    }
                }
            }
        }
    }

    private int timeSyncCounter;

    private void syncHealthAndTime() {
        for (ServerPlayer sp : players) {
            if (sp.player.health <= 0) {
                // Respawn in place at full health (no teleport packet yet).
                sp.player.revive();
            }
            if (sp.player.health != sp.lastSentHealth) {
                sp.send(new Packets.Health(sp.player.health));
                sp.lastSentHealth = sp.player.health;
            }
        }
        if (++timeSyncCounter >= TIME_SYNC_INTERVAL) {
            timeSyncCounter = 0;
            for (ServerPlayer sp : players) {
                sp.send(new Packets.Time(world.time()));
            }
        }
    }

    // ---- helpers --------------------------------------------------------

    private void broadcastBlock(int x, int y, int z, int id, int meta) {
        long key = World.chunkKey(x >> 4, z >> 4);
        for (ServerPlayer sp : players) {
            if (sp.sentChunks.contains(key)) {
                sp.send(new Packets.BlockChange(x, y, z, id, meta));
            }
        }
    }

    private void broadcastChat(String message) {
        System.out.println("[chat] " + message);
        for (ServerPlayer sp : players) {
            sp.send(new Packets.Chat(message));
        }
    }

    private static boolean within(Player player, double x, double z, double range) {
        double dx = player.x - x;
        double dz = player.z - z;
        return dx * dx + dz * dz <= range * range;
    }

    private static boolean isFinite(double v) {
        return !Double.isNaN(v) && !Double.isInfinite(v);
    }

    private record PendingLogin(Connection connection, String name) {
    }
}
