package com.minecraft.client;

import com.minecraft.audio.Sound;
import com.minecraft.audio.SoundEngine;
import com.minecraft.audio.SoundRegistry;
import com.minecraft.block.Block;
import com.minecraft.block.FurnaceEntity;
import com.minecraft.entity.GameMode;
import com.minecraft.entity.Mob;
import com.minecraft.entity.PerspectiveMode;
import com.minecraft.entity.Player;
import com.minecraft.entity.SpawnManager;
import com.minecraft.gui.CreateWorldScreen;
import com.minecraft.gui.DeathScreen;
import com.minecraft.gui.DirectConnectScreen;
import com.minecraft.gui.GuiScreen;
import com.minecraft.gui.MainMenu;
import com.minecraft.gui.OptionsScreen;
import com.minecraft.gui.PauseMenu;
import com.minecraft.gui.SkinEditorScreen;
import com.minecraft.gui.WorldSelectScreen;
import com.minecraft.item.Combat;
import com.minecraft.item.Enchantments;
import com.minecraft.item.Food;
import com.minecraft.item.Foods;
import com.minecraft.item.Inventory;
import com.minecraft.item.Item;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.item.Mining;
import com.minecraft.item.ToolType;
import com.minecraft.net.Client;
import com.minecraft.physics.AABB;
import com.minecraft.render.Renderer;
import com.minecraft.texture.SkinStorage;
import com.minecraft.util.MathUtil;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.Chunk;
import com.minecraft.world.Dimension;
import com.minecraft.world.NetherGenerator;
import com.minecraft.world.Portal;
import com.minecraft.world.RedstoneEngine;
import com.minecraft.world.SaveLoad;
import com.minecraft.world.World;
import com.minecraft.world.WorldStorage;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_1;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_A;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_D;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_E;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F3;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F4;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F5;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_T;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_CONTROL;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_N;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_CONTROL;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_S;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Y;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Z;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_MIDDLE;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;
import static org.lwjgl.glfw.GLFW.glfwPollEvents;
import static org.lwjgl.glfw.GLFW.glfwSetFramebufferSizeCallback;
import static org.lwjgl.glfw.GLFW.glfwSetWindowShouldClose;
import static org.lwjgl.glfw.GLFW.glfwSetWindowTitle;
import static org.lwjgl.glfw.GLFW.glfwSwapBuffers;
import static org.lwjgl.glfw.GLFW.glfwSwapInterval;
import static org.lwjgl.glfw.GLFW.glfwWindowShouldClose;

/**
 * Main game loop and top-level state machine: title / world-select / options
 * menus drive into the playing state, which runs a fixed 20 TPS simulation with
 * uncapped, interpolated rendering. The {@code --frames} smoke path skips the
 * menus and boots straight into a throwaway world so headless tests stay fast.
 */
public class Game {

    /** Top-level screens the game can be showing. */
    private enum State {
        MAIN_MENU, WORLD_SELECT, CREATE_WORLD, DIRECT_CONNECT, OPTIONS, SKIN_EDITOR,
        PLAYING, MULTIPLAYER, PAUSED, DEAD
    }

    private static final int TICKS_PER_SECOND = 20;
    private static final double MOUSE_SENSITIVITY = 0.0025;
    private static final double REACH = 4.5;
    /** Entities are hittable a bit closer than blocks, like Beta. */
    private static final double ATTACK_REACH = 3.5;
    private static final int ACTION_REPEAT_TICKS = 4;
    /** Pause after a block breaks before the next one starts (Beta feel). */
    private static final int BREAK_PAUSE_TICKS = 5;
    /** Ticks standing in a portal before the dimension change fires. */
    private static final int PORTAL_DELAY = 40;
    /** Blocks of travel between footstep sounds. */
    private static final double STEP_INTERVAL = 2.0;

    private final long window;
    private int width;
    private int height;
    private final int maxFrames;
    /** Quick-start parameters from the command line (smoke / --dim / --time). */
    private final long cliSeed;
    private final long cliStartTime;
    private final Dimension cliDimension;

    private int renderDistance;

    private State state;
    private State optionsReturn = State.MAIN_MENU;

    private final Map<Dimension, World> worlds = new HashMap<>();
    private World world;
    private int portalTimer;
    /** True while still inside the portal just arrived through; blocks re-trip. */
    private boolean portalImmune;
    /** First-person hand animation: swing arc progress and walk-bob state. */
    private float handSwing;
    private boolean handSwinging;
    private float bobPhase;
    private float bobAmount;
    private Player player;
    private final Camera camera = new Camera();
    private final Renderer renderer = new Renderer();
    private final InputHandler input;
    private final InventoryScreen inventoryScreen = new InventoryScreen();
    private final CreativeScreen creativeScreen = new CreativeScreen();
    private final FurnaceScreen furnaceScreen = new FurnaceScreen();
    private final EnchantScreen enchantScreen = new EnchantScreen();
    private final AnvilScreen anvilScreen = new AnvilScreen();
    private final ChestScreen chestScreen = new ChestScreen();
    private final TradeScreen tradeScreen = new TradeScreen();
    private SpawnManager spawnManager;
    private final double spawnX = 8.5;
    private final double spawnZ = 8.5;

    // Audio and settings.
    private final SoundEngine sound = new SoundEngine();
    private final Options options;
    private double stepDistance;

    // GUI screens.
    private final MainMenu mainMenu = new MainMenu();
    private final WorldSelectScreen worldSelect = new WorldSelectScreen();
    private final CreateWorldScreen createWorld = new CreateWorldScreen();
    private final DirectConnectScreen directConnect = new DirectConnectScreen();
    private final OptionsScreen optionsScreen;
    private final PauseMenu pauseMenu = new PauseMenu();
    private final DeathScreen deathScreen = new DeathScreen();
    private final SkinEditorScreen skinEditor = new SkinEditorScreen();

    // World persistence (rebound per save slot when a world starts).
    private final WorldStorage storage = new WorldStorage(new File("worlds"));
    private SaveLoad saveLoad;
    private boolean persist;
    /** Auto-save every 5 minutes (6000 ticks at 20 TPS). */
    private static final int AUTOSAVE_INTERVAL = 6000;
    private int autosaveTimer;

    private long seed;

    // Multiplayer: non-null while connected to a server. The session owns the
    // world/player mirror, so {@link #world}/{@link #player} point into it.
    private MultiplayerSession session;
    private final String username;
    private final String connectAddress;

    /** The local player's editable skin (modern 64x64 ARGB), shared with players. */
    private int[] localSkin;
    private boolean localSlim;
    /** Bumped whenever the skin changes so the renderer re-uploads its texture. */
    private int localSkinVersion;
    private boolean chatOpen;
    /** Last hotbar slot reported to the server (held-item sync); -1 = unsent. */
    private int lastHeldSlot = -1;
    private final StringBuilder chatBuffer = new StringBuilder();
    /** Singleplayer chat history (command feedback and echoed messages). */
    private final java.util.List<String> localChat = new java.util.ArrayList<>();
    /** Command block being edited via the chat line, or null when none. */
    private int[] cmdEditPos;

    /** General-purpose RNG for random drops (seeds, XP amounts). */
    private final Random random = new Random();

    // Sleeping: head-block position, fast-forward progress and time bounds.
    private int[] sleepBed;
    private int sleepTick;
    private long sleepStartTime;
    private long sleepWakeTime;
    /** Real ticks to fast-forward a night (~2 s at 20 TPS). */
    private static final int SLEEP_DURATION = 40;

    /** Centered raid title text and the ticks it stays fully shown / fading. */
    private String raidTitle = "";
    private int raidTitleTicks;

    private int breakPause;
    private int placeCooldown;
    /** Block currently being mined and accumulated break progress (0..1). */
    private int breakX;
    private int breakY;
    private int breakZ;
    private double breakProgress;

    public Game(long window, int width, int height, long seed, int maxFrames, long startTime,
                Dimension startDimension, String startWorldSlot, boolean menuSmoke,
                boolean editorSmoke, String connectAddress, String username) {
        this.window = window;
        this.width = width;
        this.height = height;
        this.maxFrames = maxFrames;
        this.cliSeed = seed;
        this.cliStartTime = startTime;
        this.cliDimension = startDimension;
        this.connectAddress = connectAddress;
        this.username = username == null ? "Player" : username;

        glfwSetFramebufferSizeCallback(window, (w, newWidth, newHeight) -> {
            this.width = Math.max(1, newWidth);
            this.height = Math.max(1, newHeight);
        });

        input = new InputHandler(window);
        // Load mods before the atlas is built so their generated tiles are baked
        // into the texture on init(); registrations stay if registries are warm.
        com.minecraft.mod.ModLoader.scan();
        renderer.init();

        options = new Options(new File("options.txt"));
        options.load();
        renderDistance = options.renderDistance;
        optionsScreen = new OptionsScreen(options);

        // Load the player's saved skin (or the procedural default) up front so it
        // is available to the editor on the title screen and to every world.
        localSkin = SkinStorage.loadOrDefault(this.username);
        localSlim = options.slimModel;

        // Bring up audio and bake every procedural clip. Headless/driverless
        // hosts disable the engine, so the registry calls become no-ops.
        sound.init();
        SoundRegistry.registerAll(sound);
        Sound.setEngine(sound);
        applyOptions();

        if (menuSmoke) {
            // Smoke the menu render path without a world.
            enterMainMenu();
        } else if (editorSmoke) {
            // Smoke the skin editor render path (3D preview + 2D canvas).
            enterSkinEditor();
        } else if (connectAddress != null) {
            // Direct boot into a multiplayer session.
            startMultiplayer(connectAddress);
        } else if (startWorldSlot != null) {
            // Direct boot into a named persistent slot (skips the menus).
            startWorld(startWorldSlot, true);
        } else if (maxFrames > 0) {
            // Smoke run: straight into a throwaway, non-persistent world.
            startWorld("smoke", false);
        } else {
            enterMainMenu();
        }
    }

    // ---- world lifecycle ------------------------------------------------

    /**
     * Boots a world from the given save slot. When {@code persistent} and a
     * save exists the seed and player come from disk; otherwise a fresh world
     * is generated from the command-line / random seed.
     */
    private void startWorld(String slot, boolean persistent) {
        worlds.clear();
        renderer.chunkRenderer().dispose();
        saveLoad = new SaveLoad(storage.dirFor(slot));
        persist = persistent;
        autosaveTimer = 0;

        SaveLoad.LevelData level = persist ? saveLoad.loadLevel() : null;
        this.seed = level != null ? level.seed : cliSeed;

        world = getWorld(Dimension.OVERWORLD);
        world.ensureChunksAround(8, 8, renderDistance, Integer.MAX_VALUE);
        spawnManager = new SpawnManager(this.seed);
        player = new Player(world);
        applyLocalIdentity(player);

        if (level != null) {
            loadPlayer(level);
            System.out.println("Loaded world '" + slot + "' (seed " + this.seed + ").");
        } else {
            newPlayer(cliStartTime, cliDimension);
            System.out.println("Created world '" + slot + "' (seed " + this.seed + ").");
        }

        state = State.PLAYING;
        input.captureCursor(true);
        System.out.println("Controls: WASD move, Space jump, Ctrl sprint, Shift sneak, "
                + "LMB break, RMB place, 1-9/scroll select, E inventory, Esc menu");
    }

    /** Fresh-world player setup: spawn position, dev kit, optional --dim drop. */
    private void newPlayer(long startTime, Dimension startDimension) {
        if (startTime >= 0) {
            world.setTime(startTime);
        }
        int ground = world.topSolidY(8, 8);
        player.setPosition(spawnX, (ground < 0 ? 80 : ground + 1), spawnZ);

        // Dev kit: portal materials plus redstone components for testing until
        // the full survival material chain exists.
        player.inventory.add(ItemRegistry.FLINT_AND_STEEL, 1);
        player.inventory.add(BlockRegistry.OBSIDIAN, 16);
        player.inventory.add(BlockRegistry.GLOWSTONE, 8);
        player.inventory.add(ItemRegistry.REDSTONE_DUST, 32);
        player.inventory.add(BlockRegistry.REDSTONE_TORCH, 8);
        player.inventory.add(BlockRegistry.LEVER, 4);
        player.inventory.add(BlockRegistry.STONE_BUTTON, 4);
        player.inventory.add(BlockRegistry.REDSTONE_LAMP, 8);
        player.inventory.add(BlockRegistry.REDSTONE_BLOCK, 4);

        if (startDimension != Dimension.OVERWORLD) {
            World dest = getWorld(startDimension);
            dest.ensureChunksAround(8, 8, renderDistance, Integer.MAX_VALUE);
            world = dest;
            player.world = dest;
            int g = dest.topSolidY(8, 8);
            player.setPosition(spawnX, g < 0 ? 70 : g + 1.0, spawnZ);
        }
    }

    /** Restores player position, dimension, inventory and clocks from a save. */
    private void loadPlayer(SaveLoad.LevelData level) {
        for (Map.Entry<Dimension, Long> entry : level.times.entrySet()) {
            getWorld(entry.getKey()).setTime(entry.getValue());
        }
        getWorld(Dimension.OVERWORLD).setWeatherPersisted(
                com.minecraft.world.WeatherState.byId(level.weatherState), level.weatherDuration);
        if (level.health > 0) {
            player.health = level.health;
        }
        player.hunger = level.hunger;
        player.saturation = level.saturation;
        player.selectedSlot = Math.floorMod(level.selectedSlot, 9);
        for (int slot = 0; slot < level.inventory.length; slot++) {
            player.inventory.set(slot, level.inventory[slot]);
        }
        for (int i = 0; i < level.armor.length; i++) {
            player.inventory.setArmor(i, level.armor[i]);
        }
        GameMode[] modes = GameMode.values();
        player.gameMode = modes[Math.floorMod(level.gameMode, modes.length)];
        player.flying = level.flying;
        player.hasSpawn = level.hasSpawn;
        player.spawnX = level.bedSpawnX;
        player.spawnY = level.bedSpawnY;
        player.spawnZ = level.bedSpawnZ;
        player.addXp(level.xpTotal);
        for (int id : level.recipes) {
            player.unlockRecipe(id);
        }
        player.setOtherInventory(level.otherInventory);
        World dest = getWorld(level.dimension);
        dest.ensureChunksAround(level.x, level.z, renderDistance, Integer.MAX_VALUE);
        world = dest;
        player.world = dest;
        player.setPosition(level.x, level.y, level.z);
        player.yaw = level.yaw;
        player.pitch = level.pitch;
        saveLoad.applyVillages(level.villages, getWorld(Dimension.OVERWORLD));
    }

    private void saveEverything() {
        saveLoad.saveLevel(seed, spawnX, spawnZ, player, worlds);
        for (World w : worlds.values()) {
            w.saveAll();
        }
    }

    private World getWorld(Dimension dimension) {
        return worlds.computeIfAbsent(dimension, d -> {
            World created = new World(seed, d);
            if (persist) {
                created.setChunkStore(saveLoad.storeFor(d));
            }
            return created;
        });
    }

    // ---- menu navigation ------------------------------------------------

    private void enterMainMenu() {
        state = State.MAIN_MENU;
        input.captureCursor(false);
    }

    private void enterWorldSelect() {
        worldSelect.setWorlds(storage.list());
        state = State.WORLD_SELECT;
        input.captureCursor(false);
    }

    private void enterCreateWorld() {
        createWorld.reset(storage.suggestName());
        input.consumeTyped();
        input.consumeBackspaces();
        state = State.CREATE_WORLD;
        input.captureCursor(false);
    }

    private void enterDirectConnect() {
        directConnect.reset();
        input.consumeTyped();
        input.consumeBackspaces();
        state = State.DIRECT_CONNECT;
        input.captureCursor(false);
    }

    private void enterOptions(State returnTo) {
        optionsReturn = returnTo;
        boolean inWorld = player != null && session == null;
        optionsScreen.setGameMode(inWorld, inWorld ? gameModeLabel() : "Survival");
        state = State.OPTIONS;
        input.captureCursor(false);
    }

    private String gameModeLabel() {
        return player.isCreative() ? "Creative" : "Survival";
    }

    // ---- skin editor ----------------------------------------------------

    private void enterSkinEditor() {
        skinEditor.open(localSkin, localSlim, username, localSkinVersion);
        state = State.SKIN_EDITOR;
        input.captureCursor(false);
    }

    /** Drives the skin editor each frame: tools, painting, undo/redo, dialogs. */
    private void handleSkinEditorInput() {
        skinEditor.tick();
        boolean ctrl = input.isKeyDown(GLFW_KEY_LEFT_CONTROL) || input.isKeyDown(GLFW_KEY_RIGHT_CONTROL);
        if (skinEditor.isConfirmingReset()) {
            if (input.consumeKeyPress(GLFW_KEY_Y)) {
                skinEditor.onConfirmKey(true);
            } else if (input.consumeKeyPress(GLFW_KEY_N)) {
                skinEditor.onConfirmKey(false);
            }
            input.consumeMouseDelta();
            input.consumeScroll();
            return;
        }
        if (input.consumeKeyPress(GLFW_KEY_ESCAPE)) {
            closeSkinEditor();
            input.consumeMouseDelta();
            input.consumeScroll();
            return;
        }
        if (ctrl && input.consumeKeyPress(GLFW_KEY_Z)) {
            if (input.isKeyDown(GLFW_KEY_LEFT_SHIFT)) {
                skinEditor.redo();
            } else {
                skinEditor.undo();
            }
        }
        if (ctrl && input.consumeKeyPress(GLFW_KEY_Y)) {
            skinEditor.redo();
        }

        double mxp = input.mouseX();
        double myp = input.mouseY();
        if (input.consumeMousePress(GLFW_MOUSE_BUTTON_LEFT)) {
            String action = skinEditor.onMousePress(0, mxp, myp, width, height);
            if (action != null) {
                sound.play2D("random.click", 1f, 1f);
                dispatchSkinAction(action);
                input.consumeMouseDelta();
                input.consumeScroll();
                return;
            }
        }
        if (input.consumeMousePress(GLFW_MOUSE_BUTTON_RIGHT)) {
            skinEditor.onMousePress(1, mxp, myp, width, height);
        }
        if (input.isMouseDown(GLFW_MOUSE_BUTTON_LEFT) || input.isMouseDown(GLFW_MOUSE_BUTTON_RIGHT)) {
            skinEditor.onMouseDrag(mxp, myp, width, height);
        } else {
            skinEditor.onMouseRelease();
        }
        int scroll = input.consumeScroll();
        if (scroll != 0) {
            skinEditor.onScroll(scroll, mxp, myp, width, height);
        }
        input.consumeMouseDelta();
    }

    private void dispatchSkinAction(String action) {
        switch (action) {
            case SkinEditorScreen.BACK -> closeSkinEditor();
            case SkinEditorScreen.SAVE -> saveSkin();
            case SkinEditorScreen.IMPORT -> importSkin();
            case SkinEditorScreen.EXPORT -> exportSkin();
            default -> { }
        }
    }

    /** Auto-saves and returns to the title screen. */
    private void closeSkinEditor() {
        saveSkin();
        enterMainMenu();
    }

    /** Writes the skin to disk, refreshes live state, and syncs in multiplayer. */
    private void saveSkin() {
        localSlim = skinEditor.slim();
        localSkinVersion = skinEditor.version();
        options.slimModel = localSlim;
        options.save();
        if (player != null) {
            player.slimModel = localSlim;
            player.skinVersion = localSkinVersion;
        }
        if (SkinStorage.save(username, localSkin)) {
            skinEditor.flashSaved();
            System.out.println("Saved skin to " + SkinStorage.fileFor(username).getPath());
        } else {
            skinEditor.showError("Could not save skin.");
        }
        if (session != null) {
            session.sendSkin(username, localSlim, SkinStorage.encode(localSkin));
        }
    }

    private void importSkin() {
        File file = chooseSkinFile("Import Skin", java.awt.FileDialog.LOAD);
        if (file == null) {
            return;
        }
        int[] loaded = SkinStorage.loadFile(file);
        if (loaded == null) {
            skinEditor.showError("Skin must be 64x64 pixels.");
            return;
        }
        skinEditor.replacePixels(loaded);
        localSkinVersion = skinEditor.version();
        skinEditor.showInfo("Imported " + file.getName());
    }

    private void exportSkin() {
        File file = chooseSkinFile("Export Skin PNG", java.awt.FileDialog.SAVE);
        if (file == null) {
            return;
        }
        if (!file.getName().toLowerCase().endsWith(".png")) {
            file = new File(file.getParentFile(), file.getName() + ".png");
        }
        if (SkinStorage.writeFile(file, localSkin)) {
            skinEditor.showInfo("Exported " + file.getName());
        } else {
            skinEditor.showError("Export failed.");
        }
    }

    /** Native PNG open/save dialog via AWT; null if cancelled or unavailable. */
    private File chooseSkinFile(String title, int mode) {
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            skinEditor.showError("No file dialog available.");
            return null;
        }
        try {
            java.awt.FileDialog dialog = new java.awt.FileDialog((java.awt.Frame) null, title, mode);
            if (mode == java.awt.FileDialog.SAVE) {
                dialog.setFile(username + ".png");
            }
            dialog.setFilenameFilter((dir, name) -> name.toLowerCase().endsWith(".png"));
            dialog.setVisible(true);
            String name = dialog.getFile();
            String dir = dialog.getDirectory();
            if (name == null || dir == null) {
                return null;
            }
            return new File(dir, name);
        } catch (Throwable t) {
            skinEditor.showError("File dialog unavailable.");
            return null;
        }
    }

    /** Saves and tears the world down, returning to the title screen. */
    private void exitToTitle() {
        sound.setAmbientLoop(null, 0f);
        if (session != null) {
            teardownMultiplayer();
            enterMainMenu();
            return;
        }
        if (persist) {
            saveEverything();
            System.out.println("World saved.");
        }
        worlds.clear();
        world = null;
        player = null;
        spawnManager = null;
        persist = false;
        renderer.chunkRenderer().dispose();
        enterMainMenu();
    }

    private void resumeGame() {
        state = session != null ? State.MULTIPLAYER : State.PLAYING;
        input.captureCursor(true);
    }

    private void createNewWorld() {
        String name = WorldStorage.sanitize(createWorld.worldName());
        String slot = storage.exists(name) ? storage.suggestName() : name;
        // Parse the seed field: blank → random, numeric → exact, else hashed.
        String seedText = createWorld.seedText().trim();
        long chosen;
        if (seedText.isEmpty()) {
            chosen = new Random().nextLong();
        } else {
            try {
                chosen = Long.parseLong(seedText);
            } catch (NumberFormatException e) {
                chosen = seedText.hashCode();
            }
        }
        startWorldWithSeed(slot, chosen);
    }

    /** Starts a brand-new persistent world with an explicit seed. */
    private void startWorldWithSeed(String slot, long explicitSeed) {
        worlds.clear();
        renderer.chunkRenderer().dispose();
        saveLoad = new SaveLoad(storage.dirFor(slot));
        persist = true;
        autosaveTimer = 0;
        this.seed = explicitSeed;

        world = getWorld(Dimension.OVERWORLD);
        world.ensureChunksAround(8, 8, renderDistance, Integer.MAX_VALUE);
        spawnManager = new SpawnManager(this.seed);
        player = new Player(world);
        applyLocalIdentity(player);
        player.gameMode = createWorld.gameMode();
        newPlayer(-1, Dimension.OVERWORLD);
        System.out.println("Created world '" + slot + "' (seed " + this.seed
                + ", " + player.gameMode + ").");

        state = State.PLAYING;
        input.captureCursor(true);
    }

    // ---- multiplayer lifecycle ------------------------------------------

    /** Connects to {@code host[:port]} and boots into the networked play state. */
    private void startMultiplayer(String address) {
        String host = address;
        int port = 25565;
        int colon = address.lastIndexOf(':');
        if (colon > 0) {
            host = address.substring(0, colon);
            try {
                port = Integer.parseInt(address.substring(colon + 1));
            } catch (NumberFormatException ignored) {
                // keep default port
            }
        }
        System.out.println("Connecting to " + host + ":" + port + " as " + username + "...");
        try {
            Client client = Client.connect(host, port, username);
            session = new MultiplayerSession(client);
            session.setInventoryView(inventoryScreen);
            lastHeldSlot = -1;
            world = session.world();
            player = session.player();
            applyLocalIdentity(player);
            // Announce our skin to the server as part of the login handshake.
            session.sendSkin(username, localSlim, SkinStorage.encode(localSkin));
            renderer.chunkRenderer().dispose();
            state = State.MULTIPLAYER;
            input.captureCursor(true);
            System.out.println("Connected. T to chat, Esc to disconnect.");
        } catch (Exception e) {
            System.err.println("Could not connect: " + e.getMessage());
            session = null;
            enterMainMenu();
        }
    }

    /** Drops the session and frees the client world mirror. */
    private void teardownMultiplayer() {
        sound.setAmbientLoop(null, 0f);
        if (session != null) {
            session.disconnect();
            session = null;
        }
        chatOpen = false;
        chatBuffer.setLength(0);
        world = null;
        player = null;
        renderer.chunkRenderer().dispose();
    }

    private void applyOptions() {
        renderDistance = options.renderDistance;
        renderer.setFov(options.fov);
        sound.setMasterVolume(options.masterVolume);
        // 1 = wait for vertical retrace (cap to refresh), 0 = uncapped.
        glfwSwapInterval(options.vsync ? 1 : 0);
    }

    /** Stamps the player with the local name, skin and saved perspective. */
    private void applyLocalIdentity(Player p) {
        p.name = username;
        p.skinPixels = localSkin;
        p.slimModel = localSlim;
        p.skinVersion = localSkinVersion;
        p.perspective = PerspectiveMode.byId(options.perspective);
    }

    /** Cycles the camera viewpoint on F5 and persists the choice. */
    private void cyclePerspective() {
        player.perspective = player.perspective.next();
        options.perspective = player.perspective.ordinal();
        options.save();
    }

    /**
     * Places the camera behind (or, in the front view, ahead of) the player and
     * raised 1.5 blocks, then pulls it in to the first wall along the way so it
     * never clips through geometry. The front view faces back at the player.
     */
    private void setThirdPersonCamera(double eyeX, double eyeY, double eyeZ,
                                      double lookX, double lookY, double lookZ) {
        boolean front = player.perspective == PerspectiveMode.THIRD_PERSON_FRONT;
        double sign = front ? 1.0 : -1.0;
        double camX = eyeX + sign * lookX * 4.0;
        double camY = eyeY + sign * lookY * 4.0 + 1.5;
        double camZ = eyeZ + sign * lookZ * 4.0;

        double dx = camX - eyeX;
        double dy = camY - eyeY;
        double dz = camZ - eyeZ;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len > 1e-6) {
            World.RayHit clip = world.raycast(eyeX, eyeY, eyeZ, dx, dy, dz, len);
            if (clip != null) {
                double t = Math.max(0.0, clip.t() - 0.1);
                camX = eyeX + dx / len * t;
                camY = eyeY + dy / len * t;
                camZ = eyeZ + dz / len * t;
            }
        }
        if (player.sneaking) {
            camY -= 0.4;
        }
        float tilt = (float) Math.toRadians(10);
        float camYaw = front ? player.yaw + (float) Math.PI : player.yaw;
        float camPitch = front ? -(player.pitch + tilt) : player.pitch + tilt;
        camera.set(camX, camY, camZ, camYaw, camPitch);
    }

    // ---- main loop ------------------------------------------------------

    public void run() {
        long lastTime = System.nanoTime();
        double tickAccumulator = 0;

        long fpsWindowStart = System.nanoTime();
        int fpsCounter = 0;
        long frames = 0;

        while (!glfwWindowShouldClose(window)) {
            long now = System.nanoTime();
            tickAccumulator += (now - lastTime) / 1.0e9 * TICKS_PER_SECOND;
            lastTime = now;
            if (tickAccumulator > 10) {
                tickAccumulator = 10;
            }

            glfwPollEvents();

            if (state == State.PLAYING || state == State.MULTIPLAYER) {
                handleFrameInput();
                while (tickAccumulator >= 1 && (state == State.PLAYING || state == State.MULTIPLAYER)) {
                    if (state == State.MULTIPLAYER) {
                        tickMultiplayer();
                    } else {
                        tick();
                    }
                    tickAccumulator -= 1;
                }
            } else {
                handleMenuInput();
                tickAccumulator = 0;
            }

            renderFrame((float) tickAccumulator);
            glfwSwapBuffers(window);

            fpsCounter++;
            if (now - fpsWindowStart >= 1_000_000_000L) {
                glfwSetWindowTitle(window, "Minecraft Classic - " + fpsCounter + " FPS");
                fpsWindowStart = now;
                fpsCounter = 0;
            }

            frames++;
            if (maxFrames > 0 && frames >= maxFrames) {
                String status = world != null
                        ? world.mobs().size() + " mobs, " + world.arrows().size() + " arrows live"
                        : "menu: " + state;
                System.out.println("Smoke test: rendered " + frames + " frames ("
                        + status + "), exiting cleanly.");
                glfwSetWindowShouldClose(window, true);
            }
        }
        if (persist && world != null && player != null) {
            saveEverything();
            System.out.println("World saved.");
        }
        if (session != null) {
            session.disconnect();
        }
        sound.dispose();
        renderer.dispose();
    }

    /** Picks the active GUI screen for the current menu state. */
    private GuiScreen activeScreen() {
        return switch (state) {
            case MAIN_MENU -> mainMenu;
            case WORLD_SELECT -> worldSelect;
            case CREATE_WORLD -> createWorld;
            case DIRECT_CONNECT -> directConnect;
            case OPTIONS -> optionsScreen;
            case PAUSED -> pauseMenu;
            case DEAD -> deathScreen;
            default -> null;
        };
    }

    private void renderFrame(float partialTick) {
        switch (state) {
            case PLAYING -> {
                render(partialTick);
                if (chatOpen || !localChat.isEmpty()) {
                    renderer.renderChatOverlay(localChat,
                            chatOpen ? chatBuffer.toString() : null, width, height);
                }
            }
            case MULTIPLAYER -> {
                render(partialTick);
                renderer.renderChatOverlay(session.chatLines(),
                        chatOpen ? chatBuffer.toString() : null, width, height);
            }
            case PAUSED -> {
                render(0f);
                renderer.renderOverlay(pauseMenu, width, height, input.mouseX(), input.mouseY());
            }
            case DEAD -> {
                render(0f);
                renderer.renderOverlay(deathScreen, width, height, input.mouseX(), input.mouseY());
            }
            case SKIN_EDITOR -> renderer.renderSkinEditor(skinEditor, width, height,
                    input.mouseX(), input.mouseY());
            default -> renderer.renderGui(activeScreen(), width, height,
                    input.mouseX(), input.mouseY());
        }
    }

    // ---- menu input -----------------------------------------------------

    private void handleMenuInput() {
        if (state == State.SKIN_EDITOR) {
            handleSkinEditorInput();
            input.endTick();
            return;
        }
        if (state == State.CREATE_WORLD) {
            createWorld.typed(input.consumeTyped(), input.consumeBackspaces());
        } else if (state == State.DIRECT_CONNECT) {
            directConnect.typed(input.consumeTyped(), input.consumeBackspaces());
        }
        boolean escape = input.consumeKeyPress(GLFW_KEY_ESCAPE);
        if (escape) {
            onMenuEscape();
        }
        if (input.consumeMousePress(GLFW_MOUSE_BUTTON_LEFT)) {
            GuiScreen screen = activeScreen();
            String action = screen == null ? null : screen.click(input.mouseX(), input.mouseY());
            if (action != null) {
                sound.play2D("random.click", 1f, 1f);
                dispatchMenuAction(action);
            }
        }
        // Menus never mine; drop any pending gameplay edges.
        input.consumeMouseDelta();
        input.consumeScroll();
        input.endTick();
    }

    private void onMenuEscape() {
        switch (state) {
            case WORLD_SELECT, OPTIONS -> {
                if (state == State.OPTIONS) {
                    options.save();
                    state = optionsReturn;
                } else {
                    enterMainMenu();
                }
            }
            case CREATE_WORLD -> enterWorldSelect();
            case DIRECT_CONNECT -> enterMainMenu();
            case PAUSED -> resumeGame();
            default -> { /* main menu / dead: Esc does nothing */ }
        }
    }

    private void dispatchMenuAction(String action) {
        switch (state) {
            case MAIN_MENU -> {
                switch (action) {
                    case MainMenu.SINGLEPLAYER -> enterWorldSelect();
                    case MainMenu.MULTIPLAYER -> enterDirectConnect();
                    case MainMenu.SKIN -> enterSkinEditor();
                    case MainMenu.OPTIONS -> enterOptions(State.MAIN_MENU);
                    case MainMenu.QUIT -> glfwSetWindowShouldClose(window, true);
                    default -> { }
                }
            }
            case WORLD_SELECT -> handleWorldSelect(action);
            case CREATE_WORLD -> handleCreateWorld(action);
            case DIRECT_CONNECT -> handleDirectConnect(action);
            case OPTIONS -> handleOptions(action);
            case PAUSED -> {
                switch (action) {
                    case PauseMenu.RESUME -> resumeGame();
                    case PauseMenu.OPTIONS -> enterOptions(State.PAUSED);
                    case PauseMenu.QUIT_TO_TITLE -> exitToTitle();
                    default -> { }
                }
            }
            case DEAD -> {
                switch (action) {
                    case DeathScreen.RESPAWN -> {
                        respawn();
                        resumeGame();
                    }
                    case DeathScreen.TITLE -> exitToTitle();
                    default -> { }
                }
            }
            default -> { }
        }
    }

    private void handleWorldSelect(String action) {
        int index = WorldSelectScreen.worldIndex(action);
        if (index >= 0) {
            worldSelect.select(index);
            return;
        }
        switch (action) {
            case WorldSelectScreen.PLAY -> {
                String slot = worldSelect.selectedWorld();
                if (slot != null) {
                    startWorld(slot, true);
                }
            }
            case WorldSelectScreen.CREATE -> enterCreateWorld();
            case WorldSelectScreen.DELETE -> {
                String slot = worldSelect.selectedWorld();
                if (slot != null) {
                    storage.delete(slot);
                    worldSelect.setWorlds(storage.list());
                }
            }
            case WorldSelectScreen.CANCEL -> enterMainMenu();
            default -> { }
        }
    }

    private void handleCreateWorld(String action) {
        switch (action) {
            case CreateWorldScreen.FOCUS_NAME, CreateWorldScreen.FOCUS_SEED ->
                    createWorld.setFocus(action);
            case CreateWorldScreen.GAME_MODE -> createWorld.toggleGameMode();
            case CreateWorldScreen.CREATE -> createNewWorld();
            case CreateWorldScreen.CANCEL -> enterWorldSelect();
            default -> { }
        }
    }

    private void handleDirectConnect(String action) {
        switch (action) {
            case DirectConnectScreen.CONNECT -> {
                String address = directConnect.address();
                if (!address.isEmpty()) {
                    startMultiplayer(address);
                }
            }
            case DirectConnectScreen.CANCEL -> enterMainMenu();
            default -> { /* the address field grabs no extra state */ }
        }
    }

    private void handleOptions(String action) {
        switch (action) {
            case OptionsScreen.RENDER_DISTANCE -> options.cycleRenderDistance();
            case OptionsScreen.FOV -> options.cycleFov();
            case OptionsScreen.VSYNC -> options.vsync = !options.vsync;
            case OptionsScreen.MASTER_DOWN -> options.changeMaster(-0.1f);
            case OptionsScreen.MASTER_UP -> options.changeMaster(0.1f);
            case OptionsScreen.MUSIC_DOWN -> options.changeMusic(-0.1f);
            case OptionsScreen.MUSIC_UP -> options.changeMusic(0.1f);
            case OptionsScreen.GAME_MODE -> {
                if (player != null) {
                    applyGameMode(player.gameMode.other());
                    optionsScreen.setGameMode(true, gameModeLabel());
                }
                return;
            }
            case OptionsScreen.DONE -> {
                options.save();
                state = optionsReturn;
                return;
            }
            default -> { }
        }
        applyOptions();
    }

    // ---- playing-state input & simulation -------------------------------

    private boolean screenVisible() {
        return inventoryScreen.isVisible() || furnaceScreen.isVisible()
                || creativeScreen.isVisible() || enchantScreen.isVisible()
                || anvilScreen.isVisible() || chestScreen.isVisible()
                || tradeScreen.isVisible();
    }

    /** Closes whichever screen is open. True if one was. */
    private boolean closeScreen() {
        if (inventoryScreen.isVisible()) {
            inventoryScreen.close(player.inventory);
        } else if (furnaceScreen.isVisible()) {
            furnaceScreen.close(player.inventory);
        } else if (creativeScreen.isVisible()) {
            creativeScreen.close();
        } else if (enchantScreen.isVisible()) {
            enchantScreen.close(player.inventory);
        } else if (anvilScreen.isVisible()) {
            anvilScreen.close(player.inventory);
        } else if (chestScreen.isVisible()) {
            chestScreen.close(player.inventory);
        } else if (tradeScreen.isVisible()) {
            tradeScreen.close();
        } else {
            return false;
        }
        input.captureCursor(true);
        return true;
    }

    private void screenClick(int button) {
        if (inventoryScreen.isVisible()) {
            inventoryScreen.mouseClick(button,
                    input.mouseX(), input.mouseY(), width, height, player, session);
        } else if (creativeScreen.isVisible()) {
            creativeScreen.mouseClick(button,
                    input.mouseX(), input.mouseY(), width, height, player.inventory,
                    input.isKeyDown(GLFW_KEY_LEFT_SHIFT));
        } else if (enchantScreen.isVisible()) {
            enchantScreen.mouseClick(button,
                    input.mouseX(), input.mouseY(), width, height, player);
        } else if (anvilScreen.isVisible()) {
            anvilScreen.mouseClick(button,
                    input.mouseX(), input.mouseY(), width, height, player);
        } else if (chestScreen.isVisible()) {
            chestScreen.mouseClick(button,
                    input.mouseX(), input.mouseY(), width, height, player.inventory);
        } else if (tradeScreen.isVisible()) {
            tradeScreen.mouseClick(button,
                    input.mouseX(), input.mouseY(), width, height, player);
        } else {
            furnaceScreen.mouseClick(button,
                    input.mouseX(), input.mouseY(), width, height, player.inventory);
        }
    }

    private void handleFrameInput() {
        // While sleeping, only Esc (cancel) responds; everything else is frozen.
        if (player != null && player.sleeping) {
            if (input.consumeKeyPress(GLFW_KEY_ESCAPE)) {
                wakeUp();
            }
            input.consumeMouseDelta();
            input.consumeScroll();
            input.endTick();
            return;
        }
        // Chat captures all typing while open (singleplayer and multiplayer).
        if (chatOpen) {
            updateChatInput();
            input.consumeMouseDelta();
            input.consumeScroll();
            input.endTick();
            return;
        }
        if (!screenVisible() && input.consumeKeyPress(GLFW_KEY_T)) {
            chatOpen = true;
            chatBuffer.setLength(0);
            input.consumeTyped();
            input.consumeBackspaces();
            input.captureCursor(false);
            input.endTick();
            return;
        }
        // F3+F4 toggles game mode (singleplayer only).
        if (state == State.PLAYING && input.isKeyDown(GLFW_KEY_F3)
                && input.consumeKeyPress(GLFW_KEY_F4)) {
            toggleGameMode();
        }
        // F5 cycles first / third-back / third-front camera views.
        if (input.consumeKeyPress(GLFW_KEY_F5)) {
            cyclePerspective();
        }
        if (input.consumeKeyPress(GLFW_KEY_E)) {
            if (!closeScreen()) {
                if (player.isCreative()) {
                    creativeScreen.open();
                } else {
                    inventoryScreen.open(false);
                }
                input.captureCursor(false);
                sound.play2D("random.click", 0.6f, 1f);
            }
        }
        if (input.consumeKeyPress(GLFW_KEY_ESCAPE)) {
            if (!closeScreen()) {
                // No GUI open: Esc pauses the game.
                state = State.PAUSED;
                input.captureCursor(false);
                return;
            }
        }

        if (screenVisible()) {
            if (inventoryScreen.isVisible()) {
                inventoryScreen.typed(input.consumeTyped(), input.consumeBackspaces());
                inventoryScreen.scroll(input.consumeScroll());
            }
            if (creativeScreen.isVisible()) {
                creativeScreen.typed(input.consumeTyped(), input.consumeBackspaces());
                creativeScreen.scroll(input.consumeScroll());
            }
            if (anvilScreen.isVisible()) {
                anvilScreen.typed(input.consumeTyped(), input.consumeBackspaces());
            }
            if (tradeScreen.isVisible()) {
                tradeScreen.scroll(input.consumeScroll());
            }
            if (input.consumeMousePress(GLFW_MOUSE_BUTTON_LEFT)) {
                screenClick(GLFW_MOUSE_BUTTON_LEFT);
            }
            if (input.consumeMousePress(GLFW_MOUSE_BUTTON_RIGHT)) {
                screenClick(GLFW_MOUSE_BUTTON_RIGHT);
            }
            // GUI clicks must never double as mining clicks on the next tick.
            input.endTick();
            input.consumeMouseDelta();
            input.consumeScroll();
            return;
        }

        if (!input.isCursorCaptured() && input.wasMousePressed(GLFW_MOUSE_BUTTON_LEFT)) {
            input.captureCursor(true);
            // The recapture click must not also break a block next tick.
            input.endTick();
        }

        double[] mouse = input.consumeMouseDelta();
        if (input.isCursorCaptured()) {
            player.yaw += (float) (mouse[0] * MOUSE_SENSITIVITY);
            player.pitch += (float) (mouse[1] * MOUSE_SENSITIVITY);
            player.pitch = MathUtil.clamp(player.pitch, (float) -Math.PI / 2, (float) Math.PI / 2);
        }

        int scroll = input.consumeScroll();
        if (scroll != 0) {
            player.selectedSlot = Math.floorMod(player.selectedSlot - scroll, 9);
        }
        for (int i = 0; i < 9; i++) {
            if (input.consumeKeyPress(GLFW_KEY_1 + i)) {
                player.selectedSlot = i;
            }
        }
    }

    private void tick() {
        if (player.sleeping) {
            tickSleep();
            input.endTick();
            return;
        }
        com.minecraft.mod.ModLoader.pollHotReload();
        com.minecraft.mod.ModEvents.bindWorld(world);
        world.advanceTime();
        world.tickWeather(java.util.List.of(player), true);
        sound.setAmbientLoop("ambient.rain", world.rainStrength() * 0.6f);
        world.ensureChunksAround(player.x, player.z, renderDistance, 4);
        world.tickFurnaces();
        world.tickCrops();
        // Redstone updates run at half tick rate, like Beta's 2-tick cadence.
        if (world.time() % 2 == 0) {
            world.tickRedstone();
        }
        for (String command : world.drainCommandActivations()) {
            runCommand(command.startsWith("/") ? command : "/" + command);
        }

        double forward = 0;
        double strafe = 0;
        if (input.isCursorCaptured()) {
            if (input.isKeyDown(GLFW_KEY_W)) forward += 1;
            if (input.isKeyDown(GLFW_KEY_S)) forward -= 1;
            if (input.isKeyDown(GLFW_KEY_D)) strafe += 1;
            if (input.isKeyDown(GLFW_KEY_A)) strafe -= 1;
        }
        player.tick(forward, strafe,
                input.isCursorCaptured() && input.isKeyDown(GLFW_KEY_SPACE),
                input.isKeyDown(GLFW_KEY_LEFT_CONTROL),
                input.isKeyDown(GLFW_KEY_LEFT_SHIFT));
        footsteps();
        player.discoverRecipes();
        com.minecraft.mod.ModEvents.postPlayerTick(player);

        if (world.dimension != Dimension.END) {
            spawnManager.tick(world, player);
        }
        world.tickEntities(player);
        world.tickVillages(java.util.List.of(player));
        updateRaidTitles();
        handlePortal();

        // Safety net: should be unreachable thanks to bedrock.
        if (player.y < -64) {
            int ground = world.topSolidY(MathUtil.floor(player.x), MathUtil.floor(player.z));
            player.setPosition(player.x, ground < 0 ? 100 : ground + 1.0, player.z);
            player.velX = player.velY = player.velZ = 0;
        }

        if (player.health <= 0) {
            if (maxFrames > 0) {
                respawn(); // smoke runs never sit on the death screen
            } else {
                state = State.DEAD;
                input.captureCursor(false);
                breakProgress = 0;
                return;
            }
        }

        if (input.isCursorCaptured()) {
            handleBlockInteraction(input.isKeyDown(GLFW_KEY_LEFT_SHIFT));
        } else {
            breakProgress = 0;
        }

        if (persist && ++autosaveTimer >= AUTOSAVE_INTERVAL) {
            autosaveTimer = 0;
            saveEverything();
            System.out.println("Auto-saved.");
        }
        input.endTick();
    }

    /** Emits a material-appropriate footstep after enough ground travel. */
    private void footsteps() {
        if (!player.onGround) {
            return;
        }
        double dx = player.x - player.prevX;
        double dz = player.z - player.prevZ;
        stepDistance += Math.sqrt(dx * dx + dz * dz);
        if (stepDistance < STEP_INTERVAL) {
            return;
        }
        stepDistance = 0;
        int bx = MathUtil.floor(player.x);
        int by = MathUtil.floor(player.y) - 1;
        int bz = MathUtil.floor(player.z);
        int below = world.getBlockId(bx, by, bz);
        if (below != BlockRegistry.AIR) {
            sound.play("step." + SoundRegistry.digGroup(below),
                    player.x, player.y, player.z, 0.3f, 1f);
        }
    }

    /** Pulls one-shot raid title lines from any active raid into the HUD. */
    private void updateRaidTitles() {
        if (raidTitleTicks > 0) {
            raidTitleTicks--;
        }
        for (com.minecraft.world.VillageData village : world.villages()) {
            if (village.raid != null) {
                String message = village.raid.pollMessage();
                if (message != null) {
                    raidTitle = message;
                    raidTitleTicks = 60;
                    addChat(message);
                }
            }
        }
    }

    /** Death routes to the death screen now; this resets state for respawn. */
    private void respawn() {
        // Always respawn in the Overworld (a bed spawn lives there too), even
        // when death happened in the Nether or End — otherwise topSolidY lands
        // you on the dimension ceiling.
        double anchorX = player.hasSpawn ? player.spawnX + 0.5 : spawnX;
        double anchorZ = player.hasSpawn ? player.spawnZ + 0.5 : spawnZ;
        if (world.dimension != Dimension.OVERWORLD) {
            World overworld = getWorld(Dimension.OVERWORLD);
            overworld.ensureChunksAround(anchorX, anchorZ, renderDistance, Integer.MAX_VALUE);
            world = overworld;
            player.world = overworld;
            renderer.chunkRenderer().dispose();
            overworld.markAllChunksDirty();
        } else {
            world.ensureChunksAround(anchorX, anchorZ, renderDistance, Integer.MAX_VALUE);
        }
        // Bed spawn, if the home bed is still there.
        if (player.hasSpawn) {
            if (world.getBlockId(player.spawnX, player.spawnY, player.spawnZ) == BlockRegistry.BED) {
                player.setPosition(player.spawnX + 0.5, player.spawnY + 1.0, player.spawnZ + 0.5);
                player.revive();
                breakProgress = 0;
                System.out.println("Respawning at home bed.");
                return;
            }
            player.hasSpawn = false;
            addChat("Your home bed was missing or obstructed.");
        }
        int ground = world.topSolidY(MathUtil.floor(spawnX), MathUtil.floor(spawnZ));
        player.setPosition(spawnX, ground < 0 ? 80 : ground + 1.0, spawnZ);
        player.revive();
        breakProgress = 0;
        System.out.println("Respawning at spawn.");
    }

    /** True if any block the player's body occupies is a portal block. */
    private boolean playerInPortal() {
        int bx = MathUtil.floor(player.x);
        int bz = MathUtil.floor(player.z);
        int y0 = MathUtil.floor(player.y);
        int y1 = MathUtil.floor(player.y + player.height);
        for (int by = y0; by <= y1; by++) {
            if (world.getBlockId(bx, by, bz) == BlockRegistry.NETHER_PORTAL) {
                return true;
            }
        }
        return false;
    }

    private void handlePortal() {
        if (playerInPortal()) {
            if (!portalImmune) {
                portalTimer++;
                if (portalTimer >= PORTAL_DELAY) {
                    travelThroughPortal();
                    portalTimer = 0;
                }
            }
        } else {
            portalTimer = 0;
            portalImmune = false;
        }
    }

    /** Moves the player between the Overworld and the Nether (1:8 coords). */
    private void travelThroughPortal() {
        Dimension target = world.dimension == Dimension.NETHER
                ? Dimension.OVERWORLD : Dimension.NETHER;
        double scale = target == Dimension.NETHER ? 1.0 / 8.0 : 8.0;
        int tx = MathUtil.floor(player.x * scale);
        int tz = MathUtil.floor(player.z * scale);

        World dest = getWorld(target);
        dest.ensureChunksAround(tx, tz, renderDistance, Integer.MAX_VALUE);
        // Drop the destination portal onto real ground so the traveller doesn't
        // arrive floating high in the cavern and die descending to the floor.
        int topY = target == Dimension.NETHER
                ? NetherGenerator.CEILING - 2 : Chunk.HEIGHT - 5;
        int feet = Portal.findGround(dest, tx, tz, topY);
        int ty = feet >= 0 ? feet
                : (target == Dimension.NETHER
                        ? NetherGenerator.LAVA_LEVEL + 3 : MathUtil.floor(player.y));
        int[] spawn = Portal.buildDestination(dest, tx, ty, tz);

        world = dest;
        player.world = dest;
        renderer.chunkRenderer().dispose();
        dest.markAllChunksDirty();

        player.setPosition(spawn[0] + 0.5, spawn[1], spawn[2] + 0.5);
        player.velX = player.velY = player.velZ = 0;
        portalImmune = true;
        System.out.println("Entered the " + target + ".");
    }

    private void handleBlockInteraction(boolean sneaking) {
        if (breakPause > 0) breakPause--;
        if (placeCooldown > 0) placeCooldown--;

        double eyeY = player.y + Player.EYE_HEIGHT;
        camera.set(player.x, eyeY, player.z, player.yaw, player.pitch);
        double[] dir = camera.forward();
        World.RayHit hit = world.raycast(player.x, eyeY, player.z, dir[0], dir[1], dir[2], REACH);

        if (input.isMouseDown(GLFW_MOUSE_BUTTON_LEFT)) {
            // Swinging the hand: auto-repeats while the button is held.
            startSwing();
            // A fresh click attacks the mob under the crosshair, if any is
            // nearer than the targeted block.
            if (input.wasMousePressed(GLFW_MOUSE_BUTTON_LEFT)
                    && attack(player.x, eyeY, player.z, dir, hit)) {
                breakProgress = 0;
            } else {
                mine(hit);
            }
        } else {
            breakProgress = 0;
        }

        if (input.wasMousePressed(GLFW_MOUSE_BUTTON_MIDDLE) && hit != null) {
            pickBlock(hit);
        }

        ItemStack heldStack = player.inventory.get(player.selectedSlot);
        if (input.isMouseDown(GLFW_MOUSE_BUTTON_RIGHT) && !player.isCreative()
                && !heldStack.isEmpty() && player.canEat(heldStack.id())
                && eatTakesPriority(hit)) {
            handleEating(heldStack);
            return;
        }
        if (player.eatingTicks > 0) {
            player.eatingTicks = 0;
        }

        // A fresh right-click on a villager opens trading; on a zombie villager
        // it applies the cure ritual. Wins over block placement.
        if (input.wasMousePressed(GLFW_MOUSE_BUTTON_RIGHT)
                && tryInteractEntity(player.x, eyeY, player.z, dir, hit)) {
            startSwing();
            return;
        }

        boolean placeNow = input.wasMousePressed(GLFW_MOUSE_BUTTON_RIGHT)
                || (input.isMouseDown(GLFW_MOUSE_BUTTON_RIGHT) && placeCooldown <= 0);
        if (placeNow && hit != null) {
            startSwing();
            interactOrPlace(hit, sneaking);
        }
    }

    /**
     * Right-clicking a villager opens its trade screen; right-clicking a zombie
     * villager with a Splash Potion of Weakness weakens it, and with a Golden
     * Apple (once weakened) begins the cure. Returns true if handled.
     */
    private boolean tryInteractEntity(double ox, double oy, double oz, double[] dir,
                                      World.RayHit blockHit) {
        double maxT = blockHit != null ? Math.min(blockHit.t(), ATTACK_REACH) : ATTACK_REACH;
        Mob target = null;
        double bestT = maxT;
        for (Mob mob : world.mobs()) {
            if (mob.health <= 0
                    || !(mob instanceof com.minecraft.entity.mob.Villager
                    || mob instanceof com.minecraft.entity.mob.ZombieVillager)) {
                continue;
            }
            double t = mob.boundingBox().grow(0.1).rayIntersect(ox, oy, oz, dir[0], dir[1], dir[2]);
            if (t >= 0 && t < bestT) {
                bestT = t;
                target = mob;
            }
        }
        if (target == null) {
            return false;
        }
        if (target instanceof com.minecraft.entity.mob.Villager villager) {
            if (!villager.hasTrades()) {
                return false; // unemployed: nothing to trade
            }
            tradeScreen.open(villager);
            input.captureCursor(false);
            sound.play2D("random.click", 0.6f, 1f);
            placeCooldown = ACTION_REPEAT_TICKS;
            return true;
        }
        com.minecraft.entity.mob.ZombieVillager zombie = (com.minecraft.entity.mob.ZombieVillager) target;
        ItemStack held = player.inventory.get(player.selectedSlot);
        if (held.id() == ItemRegistry.POTION_WEAKNESS) {
            zombie.weaken();
            sound.play("random.fizz", zombie.x, zombie.y, zombie.z, 0.6f, 1f);
            if (!player.isCreative()) {
                player.inventory.consumeOne(player.selectedSlot);
            }
            placeCooldown = ACTION_REPEAT_TICKS;
            return true;
        }
        if (held.id() == ItemRegistry.GOLDEN_APPLE && zombie.tryCure()) {
            addChat("The zombie villager begins to shake...");
            if (!player.isCreative()) {
                player.inventory.consumeOne(player.selectedSlot);
            }
            placeCooldown = ACTION_REPEAT_TICKS;
            return true;
        }
        return false;
    }

    /** Eating wins over placing only when not aiming at a right-click block. */
    private boolean eatTakesPriority(World.RayHit hit) {
        if (hit == null) {
            return true;
        }
        return !isRightClickBlock(world.getBlockId(hit.x(), hit.y(), hit.z()));
    }

    /** Blocks whose right-click opens a GUI or toggles state (never eat then). */
    private boolean isRightClickBlock(int id) {
        return id == BlockRegistry.CRAFTING_TABLE || id == BlockRegistry.FURNACE
                || id == BlockRegistry.FURNACE_LIT || id == BlockRegistry.LEVER
                || id == BlockRegistry.STONE_BUTTON || id == BlockRegistry.COMMAND_BLOCK
                || id == BlockRegistry.BED || id == BlockRegistry.ENCHANTING_TABLE
                || id == BlockRegistry.ANVIL || id == BlockRegistry.CHEST;
    }

    /**
     * Advances the held-food eat action while the right button is held: starts
     * the timer, plays a crunch every 6 ticks, and consumes the item with its
     * nutrition (and any nausea) when the timer runs out.
     */
    private void handleEating(ItemStack held) {
        Food food = Foods.get(held.id());
        if (food == null) {
            return;
        }
        if (player.eatingTicks <= 0) {
            player.eatingTicks = food.eatDurationTicks();
            player.eatDuration = food.eatDurationTicks();
        }
        player.eatingTicks--;
        int elapsed = player.eatDuration - player.eatingTicks;
        if (elapsed % 6 == 0) {
            sound.play("random.eat", player.x, player.y + 1.4, player.z,
                    0.5f, 0.9f + random.nextFloat() * 0.2f);
        }
        if (player.eatingTicks <= 0) {
            player.applyFood(food);
            if (food.nauseaChance() > 0 && random.nextFloat() < food.nauseaChance()) {
                player.nauseaTicks = food.nauseaSeconds() * 20;
            }
            player.inventory.consumeOne(player.selectedSlot);
            sound.play("random.burp", player.x, player.y + 1.4, player.z, 0.5f, 1f);
        }
    }

    /** Swings at the nearest mob along the view ray. True if one was hit. */
    private boolean attack(double ox, double oy, double oz, double[] dir, World.RayHit blockHit) {
        double maxT = blockHit != null ? Math.min(blockHit.t(), ATTACK_REACH) : ATTACK_REACH;
        Mob target = null;
        double bestT = maxT;
        for (Mob mob : world.mobs()) {
            if (mob.health <= 0) {
                continue;
            }
            double t = mob.boundingBox().grow(0.1)
                    .rayIntersect(ox, oy, oz, dir[0], dir[1], dir[2]);
            if (t >= 0 && t < bestT) {
                bestT = t;
                target = mob;
            }
        }
        if (target == null) {
            return false;
        }
        ItemStack held = player.inventory.get(player.selectedSlot);
        target.hurt(Combat.attackDamage(held) + Enchantments.sharpnessBonus(held),
                player.x, player.z);
        int kb = Enchantments.knockbackLevel(held);
        if (kb > 0) {
            double dx = target.x - player.x;
            double dz = target.z - player.z;
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len > 1e-4) {
                target.velX += dx / len * 0.5 * kb;
                target.velZ += dz / len * 0.5 * kb;
            }
        }
        // The mob was alive when targeted; if the blow killed it, award its loot
        // straight to the inventory (no dropped-item entities yet).
        if (target.health <= 0) {
            for (int[] drop : target.dropLoot()) {
                if (drop.length == 2 && drop[1] > 0) {
                    player.inventory.add(drop[0], drop[1]);
                }
            }
            world.spawnXpOrb(target.x, target.y + 0.5, target.z, target.xpReward());
            com.minecraft.mod.ModEvents.postMobDeath(target);
            // Felling a pillager captain curses the slayer with Bad Omen.
            if (target instanceof com.minecraft.entity.mob.Pillager pillager && pillager.isCaptain()) {
                player.addEffect(com.minecraft.entity.StatusEffect.BAD_OMEN, 120000);
                addChat("You feel a sense of dread... (Bad Omen)");
            }
        }
        if (!player.isCreative()
                && held.addDamage(Enchantments.durabilityAfterUnbreaking(held, 1, random))) {
            player.inventory.set(player.selectedSlot, ItemStack.empty());
        }
        return true;
    }

    /** Survival mining: hold to accumulate progress, break at 1.0. */
    private void mine(World.RayHit hit) {
        if (hit == null || breakPause > 0) {
            breakProgress = 0;
            return;
        }
        if (player.isCreative()) {
            creativeBreak(hit.x(), hit.y(), hit.z());
            return;
        }
        if (hit.x() != breakX || hit.y() != breakY || hit.z() != breakZ) {
            breakX = hit.x();
            breakY = hit.y();
            breakZ = hit.z();
            breakProgress = 0;
        }
        Block block = BlockRegistry.get(world.getBlockId(breakX, breakY, breakZ));
        ItemStack held = player.inventory.get(player.selectedSlot);
        breakProgress += Mining.progressPerTick(block, held);
        if (breakProgress < 1) {
            return;
        }
        int brokenMeta = world.getMeta(breakX, breakY, breakZ);
        // A mod may veto the break; keep the block and pause like a finished dig.
        if (com.minecraft.mod.ModEvents.postBlockBreak(player, breakX, breakY, breakZ, block.id)) {
            breakProgress = 0;
            breakPause = BREAK_PAUSE_TICKS;
            return;
        }
        sound.play("dig." + SoundRegistry.digGroup(block.id),
                breakX + 0.5, breakY + 0.5, breakZ + 0.5, 0.7f, 1f);
        world.setBlock(breakX, breakY, breakZ, BlockRegistry.AIR);
        if (block.id == BlockRegistry.FURNACE || block.id == BlockRegistry.FURNACE_LIT) {
            FurnaceEntity entity = world.removeFurnace(breakX, breakY, breakZ);
            if (entity != null) {
                refund(entity.input);
                refund(entity.fuel);
                refund(entity.output);
            }
        }
        if (block.id == BlockRegistry.CHEST) {
            com.minecraft.block.ChestEntity chest = world.removeChest(breakX, breakY, breakZ);
            if (chest != null) {
                for (int i = 0; i < com.minecraft.block.ChestEntity.SIZE; i++) {
                    refund(chest.get(i));
                }
            }
        }
        if (block.id == BlockRegistry.BED) {
            removeOtherBedHalf(breakX, breakY, breakZ, brokenMeta);
            player.inventory.add(ItemRegistry.BED, 1);
        }
        if (isDoor(block.id)) {
            removeOtherDoorHalf(breakX, breakY, breakZ, brokenMeta);
            player.inventory.add(ItemRegistry.WOODEN_DOOR, 1);
        }
        awardBlockDrops(block, brokenMeta, held);
        int wear = Enchantments.durabilityAfterUnbreaking(held, Mining.durabilityCost(held), random);
        if (held.addDamage(wear)) {
            player.inventory.set(player.selectedSlot, ItemStack.empty());
        }
        breakProgress = 0;
        breakPause = BREAK_PAUSE_TICKS;
    }

    /** Creative: break instantly, drop nothing, no tool wear. Unbreakable stays. */
    private void creativeBreak(int bx, int by, int bz) {
        Block block = BlockRegistry.get(world.getBlockId(bx, by, bz));
        if (block.id == BlockRegistry.AIR || block.unbreakable()) {
            breakProgress = 0;
            return;
        }
        int bedMeta = world.getMeta(bx, by, bz);
        sound.play("dig." + SoundRegistry.digGroup(block.id),
                bx + 0.5, by + 0.5, bz + 0.5, 0.7f, 1f);
        world.setBlock(bx, by, bz, BlockRegistry.AIR);
        if (block.id == BlockRegistry.FURNACE || block.id == BlockRegistry.FURNACE_LIT) {
            world.removeFurnace(bx, by, bz);
        }
        if (block.id == BlockRegistry.CHEST) {
            world.removeChest(bx, by, bz);
        }
        if (block.id == BlockRegistry.BED) {
            removeOtherBedHalf(bx, by, bz, bedMeta);
        }
        if (isDoor(block.id)) {
            removeOtherDoorHalf(bx, by, bz, bedMeta);
        }
        breakProgress = 0;
        breakPause = BREAK_PAUSE_TICKS;
    }

    /** Middle-click pick: put the targeted block on the hotbar (creative). */
    private void pickBlock(World.RayHit hit) {
        int id = world.getBlockId(hit.x(), hit.y(), hit.z());
        if (id == BlockRegistry.AIR || !ItemRegistry.isBlock(id)) {
            return;
        }
        // Doors are placed from a dedicated item, not the block id.
        if (isDoor(id)) {
            if (player.isCreative()) {
                player.inventory.set(player.selectedSlot, new ItemStack(ItemRegistry.WOODEN_DOOR, 1));
            }
            return;
        }
        // Map lit variants back to their item form.
        if (id == BlockRegistry.FURNACE_LIT) id = BlockRegistry.FURNACE;
        if (id == BlockRegistry.REDSTONE_LAMP_LIT) id = BlockRegistry.REDSTONE_LAMP;
        // Command blocks carry their stored command as NBT, so always pick a
        // fresh tagged stack rather than reusing a plain one.
        if (id == BlockRegistry.COMMAND_BLOCK) {
            if (player.isCreative()) {
                ItemStack stack = new ItemStack(id, 1);
                stack.setTag(world.commandBlockCommand(hit.x(), hit.y(), hit.z()));
                player.inventory.set(player.selectedSlot, stack);
            }
            return;
        }
        // Reuse a hotbar slot already holding it, else overwrite the selected one.
        for (int i = 0; i < Inventory.HOTBAR_SIZE; i++) {
            if (player.inventory.get(i).id() == id) {
                player.selectedSlot = i;
                return;
            }
        }
        if (player.isCreative()) {
            player.inventory.set(player.selectedSlot, new ItemStack(id, 64));
        }
    }

    /**
     * Credits a broken block's drops to the inventory, with farming specials:
     * mature wheat yields 1 wheat + 2 seeds, immature yields 1 seed, and grass
     * has a 1-in-3 chance to also drop seeds.
     */
    private void awardBlockDrops(Block block, int meta, ItemStack held) {
        if (block.id == BlockRegistry.WHEAT_CROP) {
            if (meta >= 7) {
                player.inventory.add(ItemRegistry.WHEAT, 1);
                player.inventory.add(ItemRegistry.SEEDS, 2);
            } else {
                player.inventory.add(ItemRegistry.SEEDS, 1);
            }
            return;
        }
        // Leftover is lost when the inventory is full (no dropped item entities).
        if (Mining.canHarvest(block, held) && block.dropId != BlockRegistry.AIR) {
            if (Enchantments.hasSilkTouch(held)) {
                // Silk Touch drops the block itself rather than its product.
                player.inventory.add(block.id, 1);
            } else {
                int count = fortuneApplies(block.id)
                        ? Enchantments.fortuneMultiplier(held, random) : 1;
                player.inventory.add(block.dropId, count);
            }
        }
        if (block.id == BlockRegistry.GRASS && random.nextInt(3) == 0) {
            player.inventory.add(ItemRegistry.SEEDS, 1);
        }
    }

    /** Ores whose item drop benefits from the Fortune enchantment. */
    private boolean fortuneApplies(int blockId) {
        return blockId == BlockRegistry.COAL_ORE || blockId == BlockRegistry.DIAMOND_ORE
                || blockId == BlockRegistry.REDSTONE_ORE;
    }

    /** Returns spilled furnace contents to the inventory on break. */
    private void refund(ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        int leftover = player.inventory.add(stack);
        if (leftover > 0) {
            System.out.println("Inventory full: lost " + leftover + "x "
                    + ItemRegistry.name(stack.id()));
        }
    }

    // ---- beds & sleeping ------------------------------------------------

    /** Cardinal offset {dx, dz} for a bed facing (0=N,1=E,2=S,3=W). */
    private static int[] facingDelta(int facing) {
        return switch (facing & 3) {
            case 1 -> new int[]{1, 0};   // east
            case 2 -> new int[]{0, 1};   // south
            case 3 -> new int[]{-1, 0};  // west
            default -> new int[]{0, -1}; // north
        };
    }

    /** Head-block position of the bed touched at (x,y,z), from its metadata. */
    private int[] bedHead(int x, int y, int z, int meta) {
        if ((meta & 4) != 0) {
            return new int[]{x, y, z};
        }
        int[] d = facingDelta(meta & 3);
        return new int[]{x + d[0], y, z + d[1]};
    }

    /** Places a two-block bed: foot at the clicked face, head in player facing. */
    private void placeBed(World.RayHit hit) {
        int fx = hit.x() + hit.face().dx;
        int fy = hit.y() + hit.face().dy;
        int fz = hit.z() + hit.face().dz;
        if (world.getBlockId(fx, fy, fz) != BlockRegistry.AIR) {
            return;
        }
        double dirX = Math.sin(player.yaw);
        double dirZ = -Math.cos(player.yaw);
        int facing;
        if (Math.abs(dirX) > Math.abs(dirZ)) {
            facing = dirX > 0 ? 1 : 3;
        } else {
            facing = dirZ > 0 ? 2 : 0;
        }
        int[] d = facingDelta(facing);
        int hx = fx + d[0];
        int hy = fy;
        int hz = fz + d[1];
        if (world.getBlockId(hx, hy, hz) != BlockRegistry.AIR) {
            return; // head spot blocked: fail silently
        }
        world.setBlock(fx, fy, fz, BlockRegistry.BED, facing);
        world.setBlock(hx, hy, hz, BlockRegistry.BED, facing | 4);
        sound.play("dig.wood", fx + 0.5, fy + 0.5, fz + 0.5, 0.6f, 0.8f);
        if (!player.isCreative()) {
            player.inventory.consumeOne(player.selectedSlot);
        }
        placeCooldown = ACTION_REPEAT_TICKS;
    }

    /** Clears the bed half paired with the one at (x,y,z), if still present. */
    private void removeOtherBedHalf(int x, int y, int z, int meta) {
        int[] d = facingDelta(meta & 3);
        int ox;
        int oz;
        if ((meta & 4) != 0) {
            ox = x - d[0];
            oz = z - d[1];
        } else {
            ox = x + d[0];
            oz = z + d[1];
        }
        if (world.getBlockId(ox, y, oz) == BlockRegistry.BED) {
            world.setBlock(ox, y, oz, BlockRegistry.AIR);
        }
    }

    // ---- doors ----------------------------------------------------------

    private static boolean isDoor(int id) {
        return id == BlockRegistry.WOODEN_DOOR || id == BlockRegistry.WOODEN_DOOR_OPEN;
    }

    /**
     * Places a two-tall door against the clicked face. The lower half occupies
     * the adjacent cell; the upper half (meta bit 4) sits above it. Facing
     * (meta bits 0-1) is derived from the player's view so the door faces them.
     */
    private void placeDoor(World.RayHit hit) {
        int bx = hit.x() + hit.face().dx;
        int by = hit.y() + hit.face().dy;
        int bz = hit.z() + hit.face().dz;
        if (by < 0 || by + 1 >= Chunk.HEIGHT) {
            return;
        }
        if (world.getBlockId(bx, by, bz) != BlockRegistry.AIR
                || world.getBlockId(bx, by + 1, bz) != BlockRegistry.AIR) {
            return; // need two clear cells stacked
        }
        double dirX = Math.sin(player.yaw);
        double dirZ = -Math.cos(player.yaw);
        int facing;
        if (Math.abs(dirX) > Math.abs(dirZ)) {
            facing = dirX > 0 ? 1 : 3;
        } else {
            facing = dirZ > 0 ? 2 : 0;
        }
        world.setBlock(bx, by, bz, BlockRegistry.WOODEN_DOOR, facing);
        world.setBlock(bx, by + 1, bz, BlockRegistry.WOODEN_DOOR, facing | 4);
        sound.play("dig.wood", bx + 0.5, by + 0.5, bz + 0.5, 0.6f, 0.8f);
        if (!player.isCreative()) {
            player.inventory.consumeOne(player.selectedSlot);
        }
        placeCooldown = ACTION_REPEAT_TICKS;
    }

    /** Swaps both halves of the door at (x,y,z) between open and closed. */
    private void toggleDoor(int x, int y, int z) {
        int meta = world.getMeta(x, y, z);
        int bottomY = (meta & 4) != 0 ? y - 1 : y;
        int bottomMeta = world.getMeta(x, bottomY, z);
        int topMeta = world.getMeta(x, bottomY + 1, z);
        int current = world.getBlockId(x, bottomY, z);
        int newId = current == BlockRegistry.WOODEN_DOOR_OPEN
                ? BlockRegistry.WOODEN_DOOR : BlockRegistry.WOODEN_DOOR_OPEN;
        world.setBlock(x, bottomY, z, newId, bottomMeta);
        if (isDoor(world.getBlockId(x, bottomY + 1, z))) {
            world.setBlock(x, bottomY + 1, z, newId, topMeta);
        }
        sound.play("random.door", x + 0.5, y + 0.5, z + 0.5, 0.6f, 1f);
    }

    /** Clears the door half paired with the one at (x,y,z), if still present. */
    private void removeOtherDoorHalf(int x, int y, int z, int meta) {
        int otherY = (meta & 4) != 0 ? y - 1 : y + 1;
        if (isDoor(world.getBlockId(x, otherY, z))) {
            world.setBlock(x, otherY, z, BlockRegistry.AIR);
        }
    }

    /** Attempts to sleep in the bed touched at (x,y,z), reporting any blocker. */
    private void trySleep(int x, int y, int z) {
        int meta = world.getMeta(x, y, z);
        if (world.dimension != Dimension.OVERWORLD) {
            addChat("You can not sleep in this dimension.");
            int[] head = bedHead(x, y, z, meta);
            world.explode(null, head[0] + 0.5, head[1] + 0.5, head[2] + 0.5, 3f, player);
            return;
        }
        long tod = world.timeOfDay();
        if (tod < 12541 || tod > 23458) {
            addChat("You can only sleep at night.");
            return;
        }
        if ((meta & 8) != 0) {
            addChat("This bed is occupied.");
            return;
        }
        int[] head = bedHead(x, y, z, meta);
        for (Mob mob : world.mobs()) {
            if (!mob.hostile() || mob.health <= 0) {
                continue;
            }
            double dx = mob.x - (head[0] + 0.5);
            double dy = mob.y - head[1];
            double dz = mob.z - (head[2] + 0.5);
            if (dx * dx + dy * dy + dz * dz <= 64) {
                addChat("You may not rest now, there are monsters nearby.");
                return;
            }
        }
        beginSleep(head);
    }

    private void beginSleep(int[] head) {
        player.sleeping = true;
        sleepBed = head;
        setBedOccupied(head, true);
        sleepStartTime = world.time();
        sleepWakeTime = world.time() - world.timeOfDay() + World.DAY_LENGTH;
        sleepTick = 0;
        player.hasSpawn = true;
        player.spawnX = head[0];
        player.spawnY = head[1];
        player.spawnZ = head[2];
        input.captureCursor(false);
        breakProgress = 0;
        addChat("Sleeping through the night...");
    }

    /** Fast-forwards toward dawn; on completion despawns distant hostiles. */
    private void tickSleep() {
        sleepTick++;
        double f = Math.min(1.0, (double) sleepTick / SLEEP_DURATION);
        world.setTime((long) (sleepStartTime + (sleepWakeTime - sleepStartTime) * f));
        if (sleepTick >= SLEEP_DURATION) {
            world.mobs().removeIf(m -> m.hostile() && farFromBed(m));
            wakeUp();
        }
    }

    private boolean farFromBed(Mob mob) {
        if (sleepBed == null) {
            return false;
        }
        double dx = mob.x - (sleepBed[0] + 0.5);
        double dz = mob.z - (sleepBed[2] + 0.5);
        return dx * dx + dz * dz > 24 * 24;
    }

    private void wakeUp() {
        if (!player.sleeping) {
            return;
        }
        player.sleeping = false;
        if (sleepBed != null) {
            setBedOccupied(sleepBed, false);
        }
        sleepBed = null;
        input.captureCursor(true);
    }

    /** Sets/clears the occupied bit on both halves of a bed given its head. */
    private void setBedOccupied(int[] head, boolean occupied) {
        int hmeta = world.getMeta(head[0], head[1], head[2]);
        setOccBit(head[0], head[1], head[2], occupied);
        int[] d = facingDelta(hmeta & 3);
        int fx = head[0] - d[0];
        int fz = head[2] - d[1];
        if (world.getBlockId(fx, head[1], fz) == BlockRegistry.BED) {
            setOccBit(fx, head[1], fz, occupied);
        }
    }

    private void setOccBit(int x, int y, int z, boolean occupied) {
        int meta = world.getMeta(x, y, z);
        world.setMeta(x, y, z, occupied ? meta | 8 : meta & ~8);
    }

    /**
     * Counts bookshelves powering an enchanting table at (x,y,z), following the
     * vanilla pattern: shelves sit two blocks out in the surrounding ring, and
     * only count when the inner block (one block out, at table and head height)
     * is clear. Capped at 15 shelves (max enchant level 30).
     */
    private int countBookshelves(int x, int y, int z) {
        int shelves = 0;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                // The one-block gap (at both heights) must be air.
                if (world.getBlockId(x + dx, y, z + dz) != BlockRegistry.AIR
                        || world.getBlockId(x + dx, y + 1, z + dz) != BlockRegistry.AIR) {
                    continue;
                }
                shelves += shelfAt(x + dx * 2, y, z + dz * 2);
                shelves += shelfAt(x + dx * 2, y + 1, z + dz * 2);
                if (dx != 0 && dz != 0) {
                    shelves += shelfAt(x + dx * 2, y, z + dz);
                    shelves += shelfAt(x + dx * 2, y + 1, z + dz);
                    shelves += shelfAt(x + dx, y, z + dz * 2);
                    shelves += shelfAt(x + dx, y + 1, z + dz * 2);
                }
            }
        }
        return Math.min(15, shelves);
    }

    private int shelfAt(int x, int y, int z) {
        return world.getBlockId(x, y, z) == BlockRegistry.BOOKSHELF ? 1 : 0;
    }

    private void interactOrPlace(World.RayHit hit, boolean sneaking) {
        int targetId = world.getBlockId(hit.x(), hit.y(), hit.z());
        if (targetId == BlockRegistry.CRAFTING_TABLE && !sneaking) {
            inventoryScreen.open(true);
            input.captureCursor(false);
            sound.play2D("random.click", 0.6f, 1f);
            placeCooldown = ACTION_REPEAT_TICKS;
            return;
        }
        if ((targetId == BlockRegistry.FURNACE || targetId == BlockRegistry.FURNACE_LIT) && !sneaking) {
            furnaceScreen.open(world.furnaceAt(hit.x(), hit.y(), hit.z()));
            input.captureCursor(false);
            sound.play2D("random.door", 0.5f, 1f);
            placeCooldown = ACTION_REPEAT_TICKS;
            return;
        }
        if (targetId == BlockRegistry.BED && !sneaking) {
            trySleep(hit.x(), hit.y(), hit.z());
            placeCooldown = ACTION_REPEAT_TICKS;
            return;
        }
        if (targetId == BlockRegistry.CHEST && !sneaking) {
            chestScreen.open(world.chestAt(hit.x(), hit.y(), hit.z()));
            input.captureCursor(false);
            sound.play2D("random.door", 0.5f, 1f);
            com.minecraft.world.VillageData village = world.villageNear(hit.x(), hit.z());
            if (village != null && village.chestPos != null
                    && village.chestPos[0] == hit.x() && village.chestPos[1] == hit.y()
                    && village.chestPos[2] == hit.z()) {
                village.chestLooted = true;
            }
            placeCooldown = ACTION_REPEAT_TICKS;
            return;
        }
        if (targetId == BlockRegistry.ENCHANTING_TABLE && !sneaking) {
            enchantScreen.open(countBookshelves(hit.x(), hit.y(), hit.z()));
            input.captureCursor(false);
            sound.play2D("random.click", 0.6f, 1f);
            placeCooldown = ACTION_REPEAT_TICKS;
            return;
        }
        if (targetId == BlockRegistry.ANVIL && !sneaking) {
            anvilScreen.open();
            input.captureCursor(false);
            sound.play2D("random.anvil_use", 0.4f, 1.4f);
            placeCooldown = ACTION_REPEAT_TICKS;
            return;
        }
        // Right-clicking a command block opens its command editor (operators only).
        if (targetId == BlockRegistry.COMMAND_BLOCK && !sneaking && player.isCreative()) {
            cmdEditPos = new int[]{hit.x(), hit.y(), hit.z()};
            chatOpen = true;
            chatBuffer.setLength(0);
            chatBuffer.append(world.commandBlockCommand(hit.x(), hit.y(), hit.z()));
            input.captureCursor(false);
            sound.play2D("random.click", 0.6f, 1f);
            placeCooldown = ACTION_REPEAT_TICKS;
            return;
        }
        // Flip a lever or press a button (these never place a held block).
        if (targetId == BlockRegistry.LEVER && !sneaking) {
            world.setMeta(hit.x(), hit.y(), hit.z(), world.getMeta(hit.x(), hit.y(), hit.z()) ^ 1);
            sound.play("random.click", hit.x() + 0.5, hit.y() + 0.5, hit.z() + 0.5, 0.5f, 0.6f);
            placeCooldown = ACTION_REPEAT_TICKS;
            return;
        }
        if (targetId == BlockRegistry.STONE_BUTTON && !sneaking) {
            world.setMeta(hit.x(), hit.y(), hit.z(), RedstoneEngine.BUTTON_TICKS);
            sound.play("random.click", hit.x() + 0.5, hit.y() + 0.5, hit.z() + 0.5, 0.5f, 0.6f);
            placeCooldown = ACTION_REPEAT_TICKS;
            return;
        }
        // Open or close a door (toggles both halves).
        if (isDoor(targetId) && !sneaking) {
            toggleDoor(hit.x(), hit.y(), hit.z());
            placeCooldown = ACTION_REPEAT_TICKS;
            return;
        }
        ItemStack held = player.inventory.get(player.selectedSlot);
        if (held.id() == ItemRegistry.FLINT_AND_STEEL) {
            Portal.ignite(world, hit.x() + hit.face().dx,
                    hit.y() + hit.face().dy, hit.z() + hit.face().dz);
            sound.play("random.fizz", hit.x() + 0.5, hit.y() + 0.5, hit.z() + 0.5, 0.6f, 1f);
            placeCooldown = ACTION_REPEAT_TICKS;
            return;
        }
        // Hoe: till grass/dirt into farmland (needs air above).
        Item heldItem = ItemRegistry.get(held.id());
        if (heldItem != null && heldItem.toolType == ToolType.HOE) {
            int tid = world.getBlockId(hit.x(), hit.y(), hit.z());
            if ((tid == BlockRegistry.GRASS || tid == BlockRegistry.DIRT)
                    && world.getBlockId(hit.x(), hit.y() + 1, hit.z()) == BlockRegistry.AIR) {
                world.setBlock(hit.x(), hit.y(), hit.z(), BlockRegistry.FARMLAND);
                sound.play("dig.gravel", hit.x() + 0.5, hit.y() + 0.5, hit.z() + 0.5, 0.6f, 0.9f);
                if (!player.isCreative() && held.addDamage(1)) {
                    player.inventory.set(player.selectedSlot, ItemStack.empty());
                }
                placeCooldown = ACTION_REPEAT_TICKS;
            }
            return;
        }
        // Seeds: plant a wheat crop on top of farmland.
        if (held.id() == ItemRegistry.SEEDS) {
            int tid = world.getBlockId(hit.x(), hit.y(), hit.z());
            if (tid == BlockRegistry.FARMLAND
                    && world.getBlockId(hit.x(), hit.y() + 1, hit.z()) == BlockRegistry.AIR) {
                world.setBlock(hit.x(), hit.y() + 1, hit.z(), BlockRegistry.WHEAT_CROP, 0);
                sound.play("dig.grass", hit.x() + 0.5, hit.y() + 1.5, hit.z() + 0.5, 0.6f, 0.9f);
                if (!player.isCreative()) {
                    player.inventory.consumeOne(player.selectedSlot);
                }
                placeCooldown = ACTION_REPEAT_TICKS;
            }
            return;
        }
        // Bed: an item that places the two-part bed block.
        if (held.id() == ItemRegistry.BED) {
            placeBed(hit);
            return;
        }
        // Wooden door: an item that places the two-tall door block.
        if (held.id() == ItemRegistry.WOODEN_DOOR) {
            placeDoor(hit);
            return;
        }
        // Redstone dust is an item that places the wire block.
        boolean dust = held.id() == ItemRegistry.REDSTONE_DUST;
        if (held.isEmpty() || (!held.isBlock() && !dust)) {
            return;
        }
        int px = hit.x() + hit.face().dx;
        int py = hit.y() + hit.face().dy;
        int pz = hit.z() + hit.face().dz;
        int existing = world.getBlockId(px, py, pz);
        boolean replaceable = existing == BlockRegistry.AIR || BlockRegistry.get(existing).liquid;
        int placeId = dust ? BlockRegistry.REDSTONE_WIRE : held.id();
        AABB blockBox = new AABB(px, py, pz, px + 1, py + 1, pz + 1);
        boolean blocksPlayer = !BlockRegistry.get(placeId).noCollision
                && blockBox.intersects(player.boundingBox());
        if (replaceable && !blocksPlayer) {
            world.setBlock(px, py, pz, placeId);
            if (placeId == BlockRegistry.COMMAND_BLOCK && held.tag() != null) {
                world.setCommandBlockCommand(px, py, pz, held.tag());
            }
            sound.play("dig." + SoundRegistry.digGroup(placeId),
                    px + 0.5, py + 0.5, pz + 0.5, 0.6f, 0.8f);
            if (!player.isCreative()) {
                player.inventory.consumeOne(player.selectedSlot);
            }
            if (placeId == BlockRegistry.PUMPKIN) {
                tryBuildIronGolem(px, py, pz);
            }
            placeCooldown = ACTION_REPEAT_TICKS;
        }
    }

    /**
     * Detects the iron-golem T-shape when a pumpkin is placed: two iron blocks
     * stacked below the pumpkin and one to each side of the upper iron block.
     * On a match, the four blocks are consumed and a (player-built, neutral)
     * golem spawns. There is no Iron Block yet, so the cross is built from
     * Blocks of Redstone-style metal — here, real iron is the Block of Iron id.
     */
    private void tryBuildIronGolem(int px, int py, int pz) {
        com.minecraft.entity.mob.IronGolem golem =
                com.minecraft.entity.mob.IronGolem.tryBuild(world, px, py, pz);
        if (golem != null) {
            world.spawnMob(golem);
            sound.play("dig.stone", px + 0.5, py - 1.5, pz + 0.5, 1f, 0.7f);
        }
    }

    // ---- multiplayer simulation -----------------------------------------

    private void tickMultiplayer() {
        if (session == null || !session.isConnected()) {
            System.out.println("Disconnected from server"
                    + (session != null && session.disconnectReason() != null
                    ? ": " + session.disconnectReason() : "."));
            teardownMultiplayer();
            enterMainMenu();
            return;
        }

        // Advance time locally for smooth lighting; the server's periodic Time
        // packets keep us in sync.
        world.advanceTime();
        // Animate rain/local thunder visuals; the server's Weather packets are
        // authoritative and overwrite the strengths whenever they change.
        world.tickWeather(java.util.List.of(player), false);
        sound.setAmbientLoop("ambient.rain", world.rainStrength() * 0.6f);

        boolean canMove = input.isCursorCaptured() && !chatOpen;
        double forward = 0;
        double strafe = 0;
        if (canMove) {
            if (input.isKeyDown(GLFW_KEY_W)) forward += 1;
            if (input.isKeyDown(GLFW_KEY_S)) forward -= 1;
            if (input.isKeyDown(GLFW_KEY_D)) strafe += 1;
            if (input.isKeyDown(GLFW_KEY_A)) strafe -= 1;
        }
        player.tick(forward, strafe,
                canMove && input.isKeyDown(GLFW_KEY_SPACE),
                canMove && input.isKeyDown(GLFW_KEY_LEFT_CONTROL),
                canMove && input.isKeyDown(GLFW_KEY_LEFT_SHIFT));
        footsteps();
        player.discoverRecipes();

        // Predicted state up, server state down.
        session.tick();

        // Report held-slot changes so other clients can render our hand item.
        if (player.selectedSlot != lastHeldSlot) {
            lastHeldSlot = player.selectedSlot;
            session.sendHeldItem(player.selectedSlot, player.inventory.get(player.selectedSlot));
        }

        if (canMove && !screenVisible()) {
            handleBlockInteractionMP(input.isKeyDown(GLFW_KEY_LEFT_SHIFT));
        } else {
            breakProgress = 0;
        }
        input.endTick();
    }

    /** Accumulates typed characters into the chat line; Enter sends, Esc cancels. */
    private void updateChatInput() {
        chatBuffer.append(input.consumeTyped());
        int backspaces = input.consumeBackspaces();
        for (int i = 0; i < backspaces && chatBuffer.length() > 0; i++) {
            chatBuffer.deleteCharAt(chatBuffer.length() - 1);
        }
        if (input.consumeKeyPress(GLFW_KEY_ENTER)) {
            String message = chatBuffer.toString().trim();
            if (cmdEditPos != null) {
                world.setCommandBlockCommand(cmdEditPos[0], cmdEditPos[1], cmdEditPos[2], message);
                addChat(message.isEmpty() ? "Command block cleared." : "Command set: " + message);
                cmdEditPos = null;
            } else if (!message.isEmpty()) {
                if (session != null) {
                    session.sendChat(message);
                } else if (message.startsWith("/")) {
                    runCommand(message);
                } else {
                    addChat("<" + username + "> " + message);
                }
            }
            chatOpen = false;
            chatBuffer.setLength(0);
            input.captureCursor(true);
        } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE)) {
            cmdEditPos = null;
            chatOpen = false;
            chatBuffer.setLength(0);
            input.captureCursor(true);
        }
    }

    /** Parses a singleplayer slash command. Supports /gamemode and /give. */
    private void runCommand(String message) {
        String[] parts = message.substring(1).trim().split("\\s+");
        String cmd = parts.length > 0 ? parts[0].toLowerCase() : "";
        // Give mods first crack at the command; a handled one stops here.
        String[] args = parts.length > 1 ? java.util.Arrays.copyOfRange(parts, 1, parts.length)
                : new String[0];
        com.minecraft.mod.ChatCommandEvent modEvent =
                com.minecraft.mod.ModEvents.postChatCommand(player, cmd, args);
        if (modEvent.isHandled()) {
            if (!modEvent.replyText().isEmpty()) {
                for (String line : modEvent.replyText().split("\n")) {
                    addChat(line);
                }
            }
            return;
        }
        if (cmd.equals("gamemode") || cmd.equals("gm")) {
            GameMode mode = parts.length > 1 ? GameMode.parse(parts[1]) : null;
            if (mode == null) {
                addChat("Usage: /gamemode <survival|creative>");
            } else {
                applyGameMode(mode);
            }
        } else if (cmd.equals("give")) {
            give(parts);
        } else if (cmd.equals("weather")) {
            weatherCommand(parts);
        } else if (cmd.equals("time")) {
            timeCommand(parts);
        } else if (cmd.equals("mod")) {
            modCommand(args);
        } else {
            addChat("Unknown command: " + cmd);
        }
    }

    /** {@code /mod list|enable|disable}. List works; enable/disable are stubs. */
    private void modCommand(String[] args) {
        String sub = args.length > 0 ? args[0].toLowerCase() : "list";
        switch (sub) {
            case "list" -> {
                var mods = com.minecraft.mod.ModLoader.loaded();
                if (mods.isEmpty()) {
                    addChat("No mods loaded.");
                } else {
                    addChat(mods.size() + " mod(s) loaded:");
                    for (var m : mods) {
                        addChat(" - " + m.id + " (" + m.name + " v" + m.version + ")");
                    }
                }
            }
            case "enable", "disable" -> addChat("/mod " + sub + ": not yet implemented");
            default -> addChat("Usage: /mod <list|enable|disable> [id]");
        }
    }

    /** {@code /weather <clear|rain|thunder>} — applied directly in singleplayer. */
    private void weatherCommand(String[] parts) {
        com.minecraft.world.WeatherState state = parts.length > 1 ? switch (parts[1].toLowerCase()) {
            case "clear", "sun", "sunny" -> com.minecraft.world.WeatherState.CLEAR;
            case "rain", "rainy" -> com.minecraft.world.WeatherState.RAIN;
            case "thunder", "storm" -> com.minecraft.world.WeatherState.THUNDER;
            default -> null;
        } : null;
        if (state == null) {
            addChat("Usage: /weather <clear|rain|thunder>");
            return;
        }
        world.setWeather(state);
        addChat("Weather set to " + state.name().toLowerCase());
    }

    /** {@code /time <day|night|sunrise|sunset>} — instantaneous, like vanilla. */
    private void timeCommand(String[] parts) {
        Long target = parts.length > 1 ? switch (parts[1].toLowerCase()) {
            case "day" -> 1000L;
            case "night" -> 13000L;
            case "sunrise" -> 23000L;
            case "sunset" -> 12000L;
            default -> null;
        } : null;
        if (target == null) {
            addChat("Usage: /time <day|night|sunrise|sunset>");
            return;
        }
        world.setTime(target);
        addChat("Time set to " + parts[1].toLowerCase());
    }

    /** {@code /give <item> [count]} — names may use spaces-as-underscores. */
    private void give(String[] parts) {
        if (parts.length < 2) {
            addChat("Usage: /give <item> [count]");
            return;
        }
        int id = ItemRegistry.idByName(parts[1]);
        if (id < 0) {
            addChat("Unknown item: " + parts[1]);
            return;
        }
        int count = 1;
        if (parts.length > 2) {
            try {
                count = Math.max(1, Integer.parseInt(parts[2]));
            } catch (NumberFormatException e) {
                addChat("Invalid count: " + parts[2]);
                return;
            }
        }
        int requested = count;
        while (count > 0) {
            int give = Math.min(count, ItemRegistry.maxStack(id));
            int leftover = player.inventory.add(new ItemStack(id, give));
            count -= give - leftover;
            if (leftover > 0) {
                break;
            }
        }
        addChat("Gave " + (requested - count) + "x " + ItemRegistry.name(id));
    }

    /** F3+F4 cycles between the two modes. */
    private void toggleGameMode() {
        applyGameMode(player.gameMode.other());
    }

    private void applyGameMode(GameMode mode) {
        player.setGameMode(mode);
        breakProgress = 0;
        addChat("Game mode set to " + (mode == GameMode.CREATIVE ? "Creative" : "Survival"));
    }

    private void addChat(String line) {
        localChat.add(line);
        while (localChat.size() > 50) {
            localChat.remove(0);
        }
        System.out.println(line);
    }

    /**
     * Networked block interaction: mining and placing send requests and wait
     * for the server's authoritative {@code BlockChange}; attacks send the
     * target's entity id. Block state is never mutated locally.
     */
    private void handleBlockInteractionMP(boolean sneaking) {
        if (breakPause > 0) breakPause--;
        if (placeCooldown > 0) placeCooldown--;

        double eyeY = player.y + Player.EYE_HEIGHT;
        camera.set(player.x, eyeY, player.z, player.yaw, player.pitch);
        double[] dir = camera.forward();
        World.RayHit hit = world.raycast(player.x, eyeY, player.z, dir[0], dir[1], dir[2], REACH);

        if (input.isMouseDown(GLFW_MOUSE_BUTTON_LEFT)) {
            startSwing();
            if (input.wasMousePressed(GLFW_MOUSE_BUTTON_LEFT)
                    && attackMP(player.x, eyeY, player.z, dir, hit)) {
                breakProgress = 0;
            } else {
                mineMP(hit);
            }
        } else {
            breakProgress = 0;
        }

        ItemStack heldStack = player.inventory.get(player.selectedSlot);
        if (input.isMouseDown(GLFW_MOUSE_BUTTON_RIGHT) && !player.isCreative()
                && !heldStack.isEmpty() && player.canEat(heldStack.id())
                && eatTakesPriority(hit)) {
            handleEating(heldStack);
            return;
        }
        if (player.eatingTicks > 0) {
            player.eatingTicks = 0;
        }

        boolean placeNow = input.wasMousePressed(GLFW_MOUSE_BUTTON_RIGHT)
                || (input.isMouseDown(GLFW_MOUSE_BUTTON_RIGHT) && placeCooldown <= 0);
        if (placeNow && hit != null) {
            startSwing();
            placeMP(hit);
        }
    }

    private boolean attackMP(double ox, double oy, double oz, double[] dir, World.RayHit blockHit) {
        double maxT = blockHit != null ? Math.min(blockHit.t(), ATTACK_REACH) : ATTACK_REACH;
        Mob target = null;
        double bestT = maxT;
        for (Mob mob : world.mobs()) {
            if (mob.health <= 0) {
                continue;
            }
            double t = mob.boundingBox().grow(0.1)
                    .rayIntersect(ox, oy, oz, dir[0], dir[1], dir[2]);
            if (t >= 0 && t < bestT) {
                bestT = t;
                target = mob;
            }
        }
        if (target == null) {
            return false;
        }
        session.sendAttack(session.idOf(target));
        return true;
    }

    private void mineMP(World.RayHit hit) {
        if (hit == null || breakPause > 0) {
            breakProgress = 0;
            return;
        }
        if (hit.x() != breakX || hit.y() != breakY || hit.z() != breakZ) {
            breakX = hit.x();
            breakY = hit.y();
            breakZ = hit.z();
            breakProgress = 0;
        }
        Block block = BlockRegistry.get(world.getBlockId(breakX, breakY, breakZ));
        ItemStack held = player.inventory.get(player.selectedSlot);
        breakProgress += Mining.progressPerTick(block, held);
        if (breakProgress < 1) {
            return;
        }
        sound.play("dig." + SoundRegistry.digGroup(block.id),
                breakX + 0.5, breakY + 0.5, breakZ + 0.5, 0.7f, 1f);
        session.sendBreak(breakX, breakY, breakZ);
        // The server doesn't track per-player inventories, so harvest drops are
        // credited locally for the survival feel.
        if (Mining.canHarvest(block, held) && block.dropId != BlockRegistry.AIR) {
            player.inventory.add(block.dropId, 1);
        }
        breakProgress = 0;
        breakPause = BREAK_PAUSE_TICKS;
    }

    private void placeMP(World.RayHit hit) {
        ItemStack held = player.inventory.get(player.selectedSlot);
        boolean dust = held.id() == ItemRegistry.REDSTONE_DUST;
        if (held.isEmpty() || (!held.isBlock() && !dust)) {
            return;
        }
        int px = hit.x() + hit.face().dx;
        int py = hit.y() + hit.face().dy;
        int pz = hit.z() + hit.face().dz;
        int existing = world.getBlockId(px, py, pz);
        boolean replaceable = existing == BlockRegistry.AIR || BlockRegistry.get(existing).liquid;
        int placeId = dust ? BlockRegistry.REDSTONE_WIRE : held.id();
        AABB blockBox = new AABB(px, py, pz, px + 1, py + 1, pz + 1);
        boolean blocksPlayer = !BlockRegistry.get(placeId).noCollision
                && blockBox.intersects(player.boundingBox());
        if (replaceable && !blocksPlayer) {
            session.sendPlace(px, py, pz, placeId);
            sound.play("dig." + SoundRegistry.digGroup(placeId),
                    px + 0.5, py + 0.5, pz + 0.5, 0.6f, 0.8f);
            player.inventory.consumeOne(player.selectedSlot);
            placeCooldown = ACTION_REPEAT_TICKS;
        }
    }

    /** Starts a hand swing if one isn't already playing (auto-repeats on hold). */
    private void startSwing() {
        if (!handSwinging) {
            handSwinging = true;
            handSwing = 0f;
        }
    }

    private void render(float partialTick) {
        // Advance the swing arc and the walk bob each rendered frame.
        if (handSwinging) {
            handSwing += 0.10f;
            if (handSwing >= 1f) {
                handSwing = 0f;
                handSwinging = false;
            }
        }
        double bdx = player.x - player.prevX;
        double bdz = player.z - player.prevZ;
        float intensity = (float) Math.min(Math.sqrt(bdx * bdx + bdz * bdz) * 5.0, 1.0);
        bobAmount += (intensity - bobAmount) * 0.4f;
        bobPhase += 0.6f;

        double eyeX = MathUtil.lerp(player.prevX, player.x, partialTick);
        double eyeY = MathUtil.lerp(player.prevY, player.y, partialTick) + Player.EYE_HEIGHT;
        double eyeZ = MathUtil.lerp(player.prevZ, player.z, partialTick);
        sound.setListener(eyeX, eyeY, eyeZ, player.yaw, player.pitch);

        // Block targeting always rays from the eye, regardless of the view mode.
        double cosPitch = Math.cos(player.pitch);
        double lookX = Math.sin(player.yaw) * cosPitch;
        double lookY = -Math.sin(player.pitch);
        double lookZ = -Math.cos(player.yaw) * cosPitch;
        World.RayHit highlight = world.raycast(eyeX, eyeY, eyeZ, lookX, lookY, lookZ, REACH);

        // Choose the view camera: sleeping bird's-eye, first person, or a third-
        // person offset (wall-clipped so it never sees through solid blocks).
        if (player.sleeping && sleepBed != null) {
            camera.set(sleepBed[0] + 0.5, sleepBed[1] + 2.6, sleepBed[2] + 1.5, player.yaw, 0.8f);
        } else if (player.perspective.isFirstPerson()) {
            camera.set(eyeX, eyeY, eyeZ, player.yaw, player.pitch);
        } else {
            setThirdPersonCamera(eyeX, eyeY, eyeZ, lookX, lookY, lookZ);
        }

        renderer.chunkRenderer().update(world, player.x, player.z, renderDistance);

        // The crack overlay belongs on the block being mined; only show it
        // while the crosshair is still on that block.
        float crackProgress = 0;
        if (breakProgress > 0 && highlight != null
                && highlight.x() == breakX && highlight.y() == breakY && highlight.z() == breakZ) {
            crackProgress = (float) breakProgress;
        }

        float eatProgress = (player.eatingTicks > 0 && player.eatDuration > 0)
                ? 1f - (float) player.eatingTicks / player.eatDuration : 0f;
        renderer.render(world, camera, width, height, renderDistance, highlight, player,
                inventoryScreen, creativeScreen, furnaceScreen, enchantScreen, anvilScreen,
                chestScreen, tradeScreen,
                input.mouseX(), input.mouseY(),
                crackProgress, partialTick,
                player.inventory.get(player.selectedSlot), handSwing, bobPhase, bobAmount,
                eatProgress, raidTitle, raidTitleTicks / 60f);
    }
}
