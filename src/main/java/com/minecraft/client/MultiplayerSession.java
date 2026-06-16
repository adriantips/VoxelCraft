package com.minecraft.client;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.entity.RemotePlayer;
import com.minecraft.item.ClickType;
import com.minecraft.item.Inventory;
import com.minecraft.item.ItemStack;
import com.minecraft.net.Client;
import com.minecraft.net.MobType;
import com.minecraft.net.Packet;
import com.minecraft.net.Packets;
import com.minecraft.world.Dimension;
import com.minecraft.world.World;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client-side world mirror for a multiplayer session. Holds a {@link World}
 * populated entirely from server packets (no local generation), a locally
 * predicted {@link Player}, and the set of networked entities (other players
 * and mobs) which live in {@code world.mobs()} so the normal renderer draws
 * them. Local mob AI never runs here — entity motion is set from the server and
 * interpolated for rendering.
 */
public final class MultiplayerSession {

    private static final int MAX_CHAT_LINES = 50;

    private final Client client;
    private final World world;
    private final Player player;
    private final int entityId;

    /** server entity id -> render shell, mirrored in {@code world.mobs()}. */
    private final Map<Integer, Mob> byId = new java.util.HashMap<>();
    private final Map<Mob, Integer> ids = new IdentityHashMap<>();
    private final List<String> chat = new ArrayList<>();
    /** Skins decoded before their player spawned, applied on the spawn packet. */
    private final Map<String, int[]> pendingSkinPixels = new java.util.HashMap<>();
    private final Map<String, Boolean> pendingSkinSlim = new java.util.HashMap<>();

    /** Bridge for the open inventory screen, so the server can drive its cursor. */
    public interface InventoryView {
        void setCursor(ItemStack cursor);
    }

    private InventoryView inventoryView;

    public void setInventoryView(InventoryView view) {
        this.inventoryView = view;
    }

    public MultiplayerSession(Client client) {
        this.client = client;
        Packets.LoginSuccess login = client.login();
        this.entityId = login.entityId();
        this.world = new World(login.seed(), parseDimension(login.dimension()));
        this.world.setTime(login.time());
        this.player = new Player(world);
        this.player.setPosition(login.x(), login.y(), login.z());
        this.player.yaw = login.yaw();
        this.player.pitch = login.pitch();
        this.player.health = login.health();
    }

    public World world() {
        return world;
    }

    public Player player() {
        return player;
    }

    public List<String> chatLines() {
        return chat;
    }

    public boolean isConnected() {
        return client.isConnected();
    }

    public String disconnectReason() {
        return client.disconnectReason();
    }

    /** Network id of a render-shell mob, or -1 if it is not server-tracked. */
    public int idOf(Mob mob) {
        Integer id = ids.get(mob);
        return id == null ? -1 : id;
    }

    /**
     * One client tick: snapshot interpolation state, apply everything the
     * server sent, refresh walk animation, and report our predicted position.
     */
    public void tick() {
        for (Mob mob : byId.values()) {
            mob.prevX = mob.x;
            mob.prevY = mob.y;
            mob.prevZ = mob.z;
            mob.prevYaw = mob.yaw;
            mob.prevHeadYaw = mob.headYaw;
        }

        Packet packet;
        while ((packet = client.poll()) != null) {
            apply(packet);
        }

        for (Mob mob : byId.values()) {
            double dx = mob.x - mob.prevX;
            double dz = mob.z - mob.prevZ;
            double horiz = Math.sqrt(dx * dx + dz * dz);
            mob.limbSwingAmount += ((float) Math.min(horiz * 4, 1.0) - mob.limbSwingAmount) * 0.4f;
            mob.limbSwing += (float) horiz * 3f;
        }

        client.send(new Packets.PlayerMove(player.x, player.y, player.z,
                player.yaw, player.pitch, player.onGround));
    }

    private void apply(Packet packet) {
        if (packet instanceof Packets.ChunkData chunk) {
            world.putNetworkChunk(chunk.chunkX(), chunk.chunkZ(), chunk.blocks(), chunk.meta());
        } else if (packet instanceof Packets.ChunkUnload unload) {
            world.removeChunk(unload.chunkX(), unload.chunkZ());
        } else if (packet instanceof Packets.BlockChange change) {
            // Ignore edits for chunks we have not been sent yet (no phantom chunks).
            if (world.getChunk(change.x() >> 4, change.z() >> 4) != null) {
                world.setBlock(change.x(), change.y(), change.z(), change.blockId(), change.meta());
            }
        } else if (packet instanceof Packets.SpawnPlayer spawn) {
            RemotePlayer remote = new RemotePlayer(world, spawn.name(),
                    spawn.x(), spawn.y(), spawn.z());
            int[] pending = pendingSkinPixels.remove(spawn.name());
            if (pending != null) {
                remote.skinPixels = pending;
                remote.slimModel = Boolean.TRUE.equals(pendingSkinSlim.remove(spawn.name()));
                remote.skinVersion++;
            }
            addEntity(spawn.entityId(), remote, spawn.yaw(), spawn.pitch());
        } else if (packet instanceof Packets.SpawnMob spawn) {
            MobType type = MobType.byId(spawn.mobType());
            if (type != null) {
                Mob mob = type.create(world, spawn.x(), spawn.y(), spawn.z());
                addEntity(spawn.entityId(), mob, spawn.yaw(), 0f);
            }
        } else if (packet instanceof Packets.EntityMove move) {
            Mob mob = byId.get(move.entityId());
            if (mob != null) {
                mob.x = move.x();
                mob.y = move.y();
                mob.z = move.z();
                mob.yaw = move.yaw();
                mob.headYaw = move.headYaw();
                mob.headPitch = move.pitch();
            }
        } else if (packet instanceof Packets.EntityDestroy destroy) {
            removeEntity(destroy.entityId());
        } else if (packet instanceof Packets.Health health) {
            player.health = health.health();
        } else if (packet instanceof Packets.Time time) {
            world.setTime(time.time());
        } else if (packet instanceof Packets.Weather weather) {
            world.setWeather(com.minecraft.world.WeatherState.byId(weather.state()),
                    weather.duration(), weather.rainStrength(), weather.thunderStrength());
        } else if (packet instanceof Packets.InventoryFull full) {
            if (full.windowId() == 0) {
                ItemStack[] slots = full.slots();
                for (int i = 0; i < slots.length && i < Inventory.SIZE; i++) {
                    player.inventory.set(i, slots[i]);
                }
            }
        } else if (packet instanceof Packets.SlotUpdate update) {
            if (update.windowId() == 0 && update.slotIndex() >= 0
                    && update.slotIndex() < Inventory.SIZE) {
                player.inventory.set(update.slotIndex(), update.contents());
            }
        } else if (packet instanceof Packets.CursorItem cursorItem) {
            if (inventoryView != null) {
                inventoryView.setCursor(cursorItem.cursor());
            }
        } else if (packet instanceof Packets.EntityHeld held) {
            Mob mob = byId.get(held.entityId());
            if (mob instanceof RemotePlayer remote) {
                remote.heldSlot = held.slot();
                remote.heldItem = held.item();
            }
        } else if (packet instanceof Packets.Skin skin) {
            applySkin(skin);
        } else if (packet instanceof Packets.Chat chatPacket) {
            addChat(chatPacket.message());
        }
    }

    /**
     * Decodes another player's skin and applies it to their avatar, or stashes
     * it until the matching {@code SpawnPlayer} arrives. Invalid PNGs are dropped.
     */
    private void applySkin(Packets.Skin skin) {
        int[] pixels = com.minecraft.texture.SkinStorage.decode(skin.pngBytes());
        if (pixels == null) {
            return;
        }
        RemotePlayer target = findRemote(skin.username());
        if (target != null) {
            target.skinPixels = pixels;
            target.slimModel = skin.slimModel();
            target.skinVersion++;
        } else {
            pendingSkinPixels.put(skin.username(), pixels);
            pendingSkinSlim.put(skin.username(), skin.slimModel());
        }
    }

    private RemotePlayer findRemote(String name) {
        for (Mob mob : byId.values()) {
            if (mob instanceof RemotePlayer remote && remote.name.equals(name)) {
                return remote;
            }
        }
        return null;
    }

    private void addEntity(int id, Mob mob, float yaw, float pitch) {
        removeEntity(id); // replace any stale shell with the same id
        mob.yaw = mob.prevYaw = mob.headYaw = mob.prevHeadYaw = yaw;
        mob.headPitch = pitch;
        byId.put(id, mob);
        ids.put(mob, id);
        world.spawnMob(mob);
    }

    private void removeEntity(int id) {
        Mob mob = byId.remove(id);
        if (mob != null) {
            ids.remove(mob);
            world.mobs().remove(mob);
        }
    }

    private void addChat(String line) {
        chat.add(line);
        while (chat.size() > MAX_CHAT_LINES) {
            chat.remove(0);
        }
    }

    public void sendChat(String message) {
        client.send(new Packets.Chat(message));
    }

    public void sendBreak(int x, int y, int z) {
        client.send(new Packets.BlockBreak(x, y, z));
    }

    public void sendPlace(int x, int y, int z, int blockId) {
        client.send(new Packets.BlockPlace(x, y, z, blockId));
    }

    public void sendAttack(int targetId) {
        if (targetId >= 0) {
            client.send(new Packets.Attack(targetId));
        }
    }

    /** Sends a slot click intent; the server echoes the authoritative result. */
    public void sendSlotClick(int windowId, int slotIndex, int button, ClickType type,
                              ItemStack cursor) {
        client.send(new Packets.SlotClick(windowId, slotIndex, button, type.ordinal(), cursor));
    }

    public void sendDropItem(boolean fullStack) {
        client.send(new Packets.DropItem(fullStack));
    }

    /** Tells the server which hotbar slot/item is held (for other clients). */
    public void sendHeldItem(int slot, ItemStack item) {
        client.send(new Packets.HeldItem(slot, item));
    }

    /** Sends our skin to the server (login handshake and on each save). */
    public void sendSkin(String username, boolean slim, byte[] pngBytes) {
        client.send(new Packets.Skin(username, slim, pngBytes));
    }

    public void disconnect() {
        client.close();
    }

    private static Dimension parseDimension(String name) {
        for (Dimension dimension : Dimension.values()) {
            if (dimension.name().equals(name)) {
                return dimension;
            }
        }
        return Dimension.OVERWORLD;
    }
}
