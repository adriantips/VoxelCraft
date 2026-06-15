package com.minecraft.world;

import com.minecraft.block.Block;
import com.minecraft.block.ChestEntity;
import com.minecraft.block.FurnaceEntity;
import com.minecraft.entity.Arrow;
import com.minecraft.entity.LivingEntity;
import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.entity.StatusEffect;
import com.minecraft.entity.XpOrb;
import com.minecraft.entity.mob.Creeper;
import com.minecraft.entity.mob.IronGolem;
import com.minecraft.entity.mob.Pig;
import com.minecraft.entity.mob.Pillager;
import com.minecraft.entity.mob.Villager;
import com.minecraft.entity.mob.ZombiePigman;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.util.Direction;
import com.minecraft.util.MathUtil;
import com.minecraft.village.Outpost;
import com.minecraft.village.Village;
import com.minecraft.village.VillagerProfession;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Block storage and chunk lifecycle. All coordinates are world coordinates
 * unless noted. Single-threaded by design for now.
 */
public class World {

    /** Game ticks in one full day/night cycle (20 minutes at 20 TPS). */
    public static final int DAY_LENGTH = 24000;

    public final long seed;
    public final Dimension dimension;

    private record BlockPos(int x, int y, int z) {
    }

    private final Map<Long, Chunk> chunks = new HashMap<>();
    private final WorldGenerator generator;
    private final LightEngine lightEngine = new LightEngine();
    private ChunkStore store;
    private final List<Mob> mobs = new ArrayList<>();
    /** Mobs queued mid-iteration (e.g. slime splits); merged after each tick. */
    private final List<Mob> pendingSpawns = new ArrayList<>();
    private final List<Arrow> arrows = new ArrayList<>();
    private final List<XpOrb> xpOrbs = new ArrayList<>();
    /** Villages in this world, keyed by superchunk; overworld only in practice. */
    private final List<VillageData> villages = new ArrayList<>();
    /** Superchunks whose pillager outpost guards have already been spawned. */
    private final java.util.Set<Long> spawnedOutposts = new java.util.HashSet<>();
    private final Map<BlockPos, FurnaceEntity> furnaces = new HashMap<>();
    private final Map<BlockPos, com.minecraft.block.ChestEntity> chests = new HashMap<>();
    /** Command text stored per command block position (its NBT payload). */
    private final Map<BlockPos, String> commandBlocks = new HashMap<>();
    /** Command blocks that fired this redstone tick, awaiting execution. */
    private final List<int[]> commandActivations = new ArrayList<>();
    /** Positions of all redstone components in loaded chunks. */
    private final java.util.Set<BlockPos> redstone = new java.util.HashSet<>();
    /** Positions of all growing wheat crops in loaded chunks. */
    private final java.util.Set<BlockPos> crops = new java.util.HashSet<>();
    /**
     * Mean ticks for a crop to advance one growth stage when lit; seven stages
     * mature in roughly one in-game day (24000 ticks).
     */
    private static final int CROP_GROW_CHANCE = 3000;
    private final RedstoneEngine redstoneEngine = new RedstoneEngine();
    private final Random cropRandom;
    /** World age in ticks; starts mid-morning so the first night is earned. */
    private long time = 2000;

    // ---- weather --------------------------------------------------------
    /** Rate the rain/thunder strengths lerp toward their targets each tick. */
    private static final float WEATHER_LERP = 0.01f;
    /** Horizontal radius (blocks) a strike can land from a player. */
    private static final int STRIKE_RADIUS = 128;
    /** Fire duration (ticks) applied to a mob struck or adjacent to a strike. */
    private static final int STRIKE_FIRE_TICKS = 160;
    private final Random weatherRandom;
    private WeatherState weatherState = WeatherState.CLEAR;
    private int weatherDuration;
    private float rainStrength;
    private float thunderStrength;
    private final List<LightningBolt> lightningBolts = new ArrayList<>();
    /** Ticks until the next lightning strike attempt while thundering. */
    private int lightningCountdown = 200;

    public World(long seed) {
        this(seed, Dimension.OVERWORLD);
    }

    public World(long seed, Dimension dimension) {
        this.seed = seed;
        this.dimension = dimension;
        this.cropRandom = new Random(seed * 0x5DEECE66DL + 0xBL);
        this.weatherRandom = new Random(seed ^ 0x7C159A11D7B3L);
        this.weatherDuration = 12000 + weatherRandom.nextInt(168001); // initial clear spell
        this.generator = switch (dimension) {
            case OVERWORLD -> new ChunkGenerator(seed);
            case NETHER -> new NetherGenerator(seed);
            case END -> new EndGenerator(seed);
        };
    }

    /** Source of saved chunks; when set, ensureChunksAround loads/persists. */
    public interface ChunkStore {
        /** Returns the saved chunk at these coords, or null if never saved. */
        Chunk load(int chunkX, int chunkZ);

        void save(Chunk chunk);
    }

    public void setChunkStore(ChunkStore store) {
        this.store = store;
    }

    /** Persists every loaded chunk through the store (no-op without one). */
    public void saveAll() {
        if (store != null) {
            for (Chunk chunk : chunks.values()) {
                store.save(chunk);
            }
        }
    }

    /** Adds every redstone component in a freshly loaded chunk to the set. */
    private void registerChunkRedstone(Chunk chunk) {
        int baseX = chunk.chunkX << 4;
        int baseZ = chunk.chunkZ << 4;
        for (int y = 0; y < chunk.maxY; y++) {
            for (int z = 0; z < Chunk.WIDTH; z++) {
                for (int x = 0; x < Chunk.WIDTH; x++) {
                    if (BlockRegistry.isRedstoneComponent(chunk.getBlockId(x, y, z))) {
                        registerRedstone(baseX + x, y, baseZ + z);
                    }
                }
            }
        }
    }

    /** Adds every wheat crop in a freshly loaded chunk to the grow set. */
    private void registerChunkCrops(Chunk chunk) {
        int baseX = chunk.chunkX << 4;
        int baseZ = chunk.chunkZ << 4;
        for (int y = 0; y < chunk.maxY; y++) {
            for (int z = 0; z < Chunk.WIDTH; z++) {
                for (int x = 0; x < Chunk.WIDTH; x++) {
                    if (chunk.getBlockId(x, y, z) == BlockRegistry.WHEAT_CROP) {
                        crops.add(new BlockPos(baseX + x, y, baseZ + z));
                    }
                }
            }
        }
    }

    /**
     * Advances loaded wheat crops: each lit, farmland-supported crop has a
     * small per-tick chance to grow one stage. Crops whose farmland is gone
     * pop off. Stage is stored as block metadata (0 seedling, 7 mature).
     */
    public void tickCrops() {
        if (crops.isEmpty()) {
            return;
        }
        for (BlockPos p : new ArrayList<>(crops)) {
            if (getBlockId(p.x, p.y, p.z) != BlockRegistry.WHEAT_CROP) {
                crops.remove(p);
                continue;
            }
            if (getBlockId(p.x, p.y - 1, p.z) != BlockRegistry.FARMLAND) {
                setBlock(p.x, p.y, p.z, BlockRegistry.AIR);
                continue;
            }
            int meta = getMeta(p.x, p.y, p.z);
            if (meta >= 7) {
                continue;
            }
            if (getSkyLight(p.x, p.y, p.z) >= 9 && cropRandom.nextInt(CROP_GROW_CHANCE) == 0) {
                setMeta(p.x, p.y, p.z, meta + 1);
                markDirty(p.x >> 4, p.z >> 4);
            }
        }
    }

    public void advanceTime() {
        time++;
    }

    public long time() {
        return time;
    }

    public void setTime(long time) {
        this.time = time;
    }

    public long timeOfDay() {
        return Math.floorMod(time, DAY_LENGTH);
    }

    /**
     * Sky brightness 0 (midnight) to 1 (day). Time 0 is dawn, 6000 noon,
     * 12000 dusk; the clamped sine gives a long full-bright day with short
     * sunrise/sunset ramps.
     */
    public float daylight() {
        double s = Math.sin(2 * Math.PI * timeOfDay() / DAY_LENGTH);
        return (float) MathUtil.clamp(0.5 + 1.3 * s, 0, 1);
    }

    /** True when no solid block shadows this position from the sky. */
    public boolean skyExposed(int x, int y, int z) {
        return topSolidY(x, z) <= y;
    }

    // ---- weather --------------------------------------------------------

    public WeatherState weatherState() {
        return weatherState;
    }

    public int weatherDuration() {
        return weatherDuration;
    }

    public float rainStrength() {
        return rainStrength;
    }

    public float thunderStrength() {
        return thunderStrength;
    }

    public List<LightningBolt> lightningBolts() {
        return lightningBolts;
    }

    /**
     * Brightness boost 0..1 the active lightning contributes to the sky this
     * frame; the renderer adds it to the day factor and whitens the sky.
     */
    public float skyFlash() {
        float flash = 0f;
        for (LightningBolt bolt : lightningBolts) {
            flash = Math.max(flash, bolt.flash());
        }
        return flash;
    }

    /**
     * Advances the weather one tick: counts down the current spell and (when
     * authoritative) rolls the next one, lerps the rain/thunder strengths toward
     * their targets, and ages out lightning. While thundering, strikes are rolled
     * near a random player; only the authoritative side applies their gameplay
     * effects (ignition and mob conversion).
     */
    public void tickWeather(List<Player> players, boolean authoritative) {
        if (!dimension.hasSky) {
            return; // weather is an Overworld phenomenon
        }
        if (authoritative && --weatherDuration <= 0) {
            rollNextWeather();
        }
        float rainTarget = weatherState.raining() ? 1f : 0f;
        float thunderTarget = weatherState.thundering() ? 1f : 0f;
        rainStrength = approach(rainStrength, rainTarget, WEATHER_LERP);
        thunderStrength = approach(thunderStrength, thunderTarget, WEATHER_LERP);

        for (int i = lightningBolts.size() - 1; i >= 0; i--) {
            if (++lightningBolts.get(i).age >= LightningBolt.LIFETIME) {
                lightningBolts.remove(i);
            }
        }
        if (weatherState.thundering() && !players.isEmpty()) {
            if (--lightningCountdown <= 0) {
                lightningCountdown = 200 + weatherRandom.nextInt(5401); // every 200-6000 ticks
                strikeLightning(players, authoritative);
            }
        }
        flushSpawns();
    }

    /**
     * Forces a lightning strike at a column, spawning the bolt and applying its
     * effects. Returns the bolt. Used by tests and any deterministic trigger.
     */
    public LightningBolt strikeLightningAt(int x, int z) {
        int groundY = Math.max(0, topSolidY(x, z));
        LightningBolt bolt = new LightningBolt(x, z, groundY, weatherRandom);
        lightningBolts.add(bolt);
        applyStrikeEffects(x, groundY, z);
        flushSpawns();
        return bolt;
    }

    /** Rolls a fresh weather spell and its randomized duration. */
    private void rollNextWeather() {
        weatherState = WeatherState.byId(weatherRandom.nextInt(3));
        weatherDuration = switch (weatherState) {
            case CLEAR -> 12000 + weatherRandom.nextInt(168001);   // 12000-180000
            case RAIN -> 12000 + weatherRandom.nextInt(12001);     // 12000-24000
            case THUNDER -> 3600 + weatherRandom.nextInt(12001);   // 3600-15600
        };
    }

    /**
     * Picks a sky-exposed spot within {@link #STRIKE_RADIUS} of a random player
     * and spawns a bolt there, applying its effects on the authoritative side.
     */
    private void strikeLightning(List<Player> players, boolean authoritative) {
        Player anchor = players.get(weatherRandom.nextInt(players.size()));
        int bx = MathUtil.floor(anchor.x) + weatherRandom.nextInt(STRIKE_RADIUS * 2 + 1) - STRIKE_RADIUS;
        int bz = MathUtil.floor(anchor.z) + weatherRandom.nextInt(STRIKE_RADIUS * 2 + 1) - STRIKE_RADIUS;
        int groundY = topSolidY(bx, bz);
        if (groundY < 0 || !skyExposed(bx, groundY + 1, bz)) {
            return; // no sky access; the strike fizzles
        }
        lightningBolts.add(new LightningBolt(bx, bz, groundY, weatherRandom));
        com.minecraft.audio.Sound.playAt("ambient.thunder", bx + 0.5, groundY + 1, bz + 0.5, 1f, 1f);
        if (authoritative) {
            applyStrikeEffects(bx, groundY, bz);
        }
    }

    /**
     * Lightning gameplay: every living mob within three blocks of the impact is
     * set ablaze; a struck pig becomes a zombie pigman and a struck creeper is
     * charged (double blast radius).
     */
    private void applyStrikeEffects(int bx, int groundY, int bz) {
        double cx = bx + 0.5;
        double cz = bz + 0.5;
        for (Mob mob : new ArrayList<>(mobs)) {
            if (mob.removed || mob.health <= 0) {
                continue;
            }
            double dx = mob.x - cx;
            double dz = mob.z - cz;
            if (dx * dx + dz * dz > 9.0 || Math.abs(mob.y - groundY) > 6) {
                continue;
            }
            if (mob instanceof Pig pig) {
                ZombiePigman pigman = new ZombiePigman(this, pig.x, pig.y, pig.z);
                pig.removed = true;
                queueSpawn(pigman);
            } else if (mob instanceof Creeper creeper) {
                creeper.chargedMultiplier = 2;
                creeper.ignite(STRIKE_FIRE_TICKS);
            } else {
                mob.ignite(STRIKE_FIRE_TICKS);
            }
        }
    }

    private static float approach(float value, float target, float step) {
        if (value < target) {
            return Math.min(target, value + step);
        }
        return Math.max(target, value - step);
    }

    /**
     * Command-driven weather change: sets the state with a fixed 6000-tick
     * duration and leaves the strengths to lerp toward the new target.
     */
    public void setWeather(WeatherState state) {
        weatherState = state;
        weatherDuration = 6000;
        lightningCountdown = 200 + weatherRandom.nextInt(5401);
    }

    /** Overwrites the full weather state from an authoritative network packet. */
    public void setWeather(WeatherState state, int duration, float rain, float thunder) {
        weatherState = state;
        weatherDuration = duration;
        rainStrength = rain;
        thunderStrength = thunder;
    }

    /** Restores persisted weather and snaps the strengths to their targets. */
    public void setWeatherPersisted(WeatherState state, int duration) {
        weatherState = state;
        weatherDuration = Math.max(1, duration);
        rainStrength = state.raining() ? 1f : 0f;
        thunderStrength = state.thundering() ? 1f : 0f;
    }

    public List<Mob> mobs() {
        return mobs;
    }

    public List<Arrow> arrows() {
        return arrows;
    }

    public List<XpOrb> xpOrbs() {
        return xpOrbs;
    }

    /** Spawns an experience orb at a position (e.g. a mob's death spot). */
    public void spawnXpOrb(double x, double y, double z, int amount) {
        if (amount > 0) {
            xpOrbs.add(new XpOrb(x, y, z, amount));
        }
    }

    public void spawnMob(Mob mob) {
        mobs.add(mob);
    }

    /**
     * Queues a mob to be added once the current iteration finishes; safe to
     * call from inside a mob loop (death-time splits, summons).
     */
    public void queueSpawn(Mob mob) {
        pendingSpawns.add(mob);
    }

    private void flushSpawns() {
        if (!pendingSpawns.isEmpty()) {
            mobs.addAll(pendingSpawns);
            pendingSpawns.clear();
        }
    }

    public void spawnArrow(Arrow arrow) {
        arrows.add(arrow);
    }

    /** Ticks all mobs and projectiles and culls the removed ones. */
    public void tickEntities(Player player) {
        for (int i = 0; i < mobs.size(); i++) {
            mobs.get(i).tick(player);
        }
        mobs.removeIf(m -> m.removed);
        for (int i = 0; i < arrows.size(); i++) {
            arrows.get(i).tick(player, mobs);
        }
        arrows.removeIf(a -> a.removed);
        for (int i = 0; i < xpOrbs.size(); i++) {
            xpOrbs.get(i).tick(player);
        }
        xpOrbs.removeIf(o -> o.removed);
        flushSpawns();
    }

    /**
     * Server variant: each mob and arrow targets the nearest of several
     * players. No-op when nobody is connected (mob AI needs a target).
     */
    public void tickEntities(List<Player> players) {
        if (players.isEmpty()) {
            return;
        }
        for (int i = 0; i < mobs.size(); i++) {
            Mob mob = mobs.get(i);
            mob.tick(nearestPlayer(players, mob.x, mob.y, mob.z));
        }
        mobs.removeIf(m -> m.removed);
        for (int i = 0; i < arrows.size(); i++) {
            Arrow arrow = arrows.get(i);
            arrow.tick(nearestPlayer(players, arrow.x, arrow.y, arrow.z), mobs);
        }
        arrows.removeIf(a -> a.removed);
        flushSpawns();
    }

    private static Player nearestPlayer(List<Player> players, double x, double y, double z) {
        Player best = null;
        double bestSq = Double.MAX_VALUE;
        for (Player player : players) {
            double dx = player.x - x;
            double dy = player.y - y;
            double dz = player.z - z;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq < bestSq) {
                bestSq = distSq;
                best = player;
            }
        }
        return best;
    }

    /** The furnace state at this position, created on first access. */
    public FurnaceEntity furnaceAt(int x, int y, int z) {
        return furnaces.computeIfAbsent(new BlockPos(x, y, z), p -> new FurnaceEntity());
    }

    /** Removes and returns the furnace state, or null if none existed. */
    public FurnaceEntity removeFurnace(int x, int y, int z) {
        return furnaces.remove(new BlockPos(x, y, z));
    }

    /** The chest state at this position, created empty on first access. */
    public com.minecraft.block.ChestEntity chestAt(int x, int y, int z) {
        return chests.computeIfAbsent(new BlockPos(x, y, z), p -> new com.minecraft.block.ChestEntity());
    }

    /** Removes and returns the chest state, or null if none existed. */
    public com.minecraft.block.ChestEntity removeChest(int x, int y, int z) {
        return chests.remove(new BlockPos(x, y, z));
    }

    // ---- villages -------------------------------------------------------

    public List<VillageData> villages() {
        return villages;
    }

    public VillageData villageForSuperchunk(int scx, int scz) {
        for (VillageData v : villages) {
            if (v.superchunkX == scx && v.superchunkZ == scz) {
                return v;
            }
        }
        return null;
    }

    /** Adds a village restored from a save (entities respawned by the caller). */
    public void addVillage(VillageData data) {
        villages.add(data);
    }

    /** The nearest village within its own radius of a point, or null. */
    public VillageData villageNear(double x, double z) {
        for (VillageData v : villages) {
            if (v.contains(x, z)) {
                return v;
            }
        }
        return null;
    }

    /** When a fresh village centre chunk generates, spawn its inhabitants once. */
    private void maybeRegisterVillage(int chunkX, int chunkZ) {
        Village layout = generator.villageCenteredAt(chunkX, chunkZ);
        if (layout == null || villageForSuperchunk(layout.superchunkX, layout.superchunkZ) != null) {
            return;
        }
        registerVillage(layout);
    }

    /**
     * Builds a {@link VillageData}, spawns its villagers (one per workstation
     * gets that job), an iron golem near the well, and fills the blacksmith
     * loot chest.
     */
    public VillageData registerVillage(Village layout) {
        VillageData data = new VillageData(layout.superchunkX, layout.superchunkZ);
        data.copyLayout(layout);

        java.util.Deque<int[]> jobs = new java.util.ArrayDeque<>(); // {x, y, z, professionOrdinal}
        for (int[] w : layout.workstations) {
            VillagerProfession prof = VillagerProfession.forWorkstation(w[3]);
            if (prof != null) {
                jobs.add(new int[]{w[0], w[1], w[2], prof.ordinal()});
            }
        }
        com.minecraft.util.BlockPos center =
                new com.minecraft.util.BlockPos(layout.centerX, layout.centerY, layout.centerZ);
        int bedIndex = 0;
        for (int[] spawn : layout.villagerSpawns) {
            VillagerProfession prof = VillagerProfession.UNEMPLOYED;
            com.minecraft.util.BlockPos workstation = null;
            if (!jobs.isEmpty()) {
                int[] job = jobs.poll();
                prof = VillagerProfession.values()[job[3]];
                workstation = new com.minecraft.util.BlockPos(job[0], job[1], job[2]);
            }
            Villager villager = new Villager(this, spawn[0] + 0.5, spawn[1], spawn[2] + 0.5, prof);
            villager.villageCenter = center;
            villager.workstation = workstation;
            if (!layout.beds.isEmpty()) {
                villager.home = layout.beds.get(bedIndex++ % layout.beds.size());
            }
            spawnMob(villager);
            data.villagers.add(villager);
        }
        if (layout.golemSpawn != null) {
            int gy = topSolidY(layout.golemSpawn[0], layout.golemSpawn[2]);
            IronGolem golem = new IronGolem(this, layout.golemSpawn[0] + 0.5,
                    gy < 0 ? layout.golemSpawn[1] : gy + 1, layout.golemSpawn[2] + 0.5);
            golem.villageCenter = center;
            spawnMob(golem);
            data.golem = golem;
        }
        if (layout.chestPos != null) {
            ChestEntity chest = chestAt(layout.chestPos[0], layout.chestPos[1], layout.chestPos[2]);
            for (int[] stack : layout.chestLoot) {
                chest.add(new ItemStack(stack[0], stack[1]));
            }
        }
        villages.add(data);
        return data;
    }

    /** Spawns an outpost's pillager guards (one captain) when its centre generates. */
    private void maybeRegisterOutpost(int chunkX, int chunkZ) {
        Outpost outpost = generator.outpostCenteredAt(chunkX, chunkZ);
        if (outpost == null) {
            return;
        }
        long key = chunkKey(outpost.superchunkX, outpost.superchunkZ);
        if (!spawnedOutposts.add(key)) {
            return;
        }
        boolean captain = true;
        for (int[] spawn : outpost.pillagerSpawns) {
            spawnMob(new Pillager(this, spawn[0] + 0.5, spawn[1], spawn[2] + 0.5, captain));
            captain = false;
        }
        if (outpost.chestPos != null) {
            ChestEntity chest = chestAt(outpost.chestPos[0], outpost.chestPos[1], outpost.chestPos[2]);
            chest.add(new ItemStack(ItemRegistry.EMERALD, 1 + (int) Math.floorMod(key, 3)));
            chest.add(new ItemStack(ItemRegistry.IRON_INGOT, 2));
        }
    }

    /** Ticks all villages (restock, golem respawn, raids) and triggers raids. */
    public void tickVillages(List<Player> players) {
        if (villages.isEmpty()) {
            return;
        }
        for (VillageData village : villages) {
            village.tick(this);
            maybeTriggerRaid(village, players);
        }
    }

    private void maybeTriggerRaid(VillageData village, List<Player> players) {
        if (village.raid != null || village.abandoned) {
            return;
        }
        for (Player player : players) {
            if (player != null && player.hasEffect(StatusEffect.BAD_OMEN)
                    && village.withinTriggerRange(player.x, player.z)) {
                player.removeEffect(StatusEffect.BAD_OMEN);
                village.raid = new Raid(player, seed ^ (village.centerX * 31L + village.centerZ));
                return;
            }
        }
    }

    /** The command stored in a command block, or "" if none/empty. */
    public String commandBlockCommand(int x, int y, int z) {
        return commandBlocks.getOrDefault(new BlockPos(x, y, z), "");
    }

    /** Stores (or clears, when blank) a command block's command. */
    public void setCommandBlockCommand(int x, int y, int z, String command) {
        BlockPos pos = new BlockPos(x, y, z);
        if (command == null || command.isBlank()) {
            commandBlocks.remove(pos);
        } else {
            commandBlocks.put(pos, command.trim());
        }
    }

    /** Queues a command block (rising power edge) for execution this tick. */
    public void queueCommandBlock(int x, int y, int z) {
        commandActivations.add(new int[]{x, y, z});
    }

    /** Removes and returns the commands of every command block fired this tick. */
    public List<String> drainCommandActivations() {
        if (commandActivations.isEmpty()) {
            return List.of();
        }
        List<String> out = new ArrayList<>(commandActivations.size());
        for (int[] p : commandActivations) {
            if (getBlockId(p[0], p[1], p[2]) == BlockRegistry.COMMAND_BLOCK) {
                String cmd = commandBlocks.get(new BlockPos(p[0], p[1], p[2]));
                if (cmd != null && !cmd.isBlank()) {
                    out.add(cmd);
                }
            }
        }
        commandActivations.clear();
        return out;
    }

    /**
     * Ticks every furnace and swaps its block between the lit and unlit ids
     * when the fire starts or dies. Entries whose block is no longer a
     * furnace (explosion, chunk unload) are dropped, contents and all.
     */
    public void tickFurnaces() {
        Iterator<Map.Entry<BlockPos, FurnaceEntity>> it = furnaces.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, FurnaceEntity> entry = it.next();
            BlockPos pos = entry.getKey();
            int id = getBlockId(pos.x, pos.y, pos.z);
            if (id != BlockRegistry.FURNACE && id != BlockRegistry.FURNACE_LIT) {
                it.remove();
                continue;
            }
            FurnaceEntity furnace = entry.getValue();
            if (furnace.tick()) {
                setBlock(pos.x, pos.y, pos.z,
                        furnace.burning() ? BlockRegistry.FURNACE_LIT : BlockRegistry.FURNACE);
            }
        }
    }

    /**
     * Creeper-style explosion: clears blocks in a jittered sphere (bedrock
     * and liquids survive) and damages/knocks back every living entity near
     * the blast, scaled by distance.
     */
    public void explode(LivingEntity source, double ex, double ey, double ez, float power, Player player) {
        com.minecraft.audio.Sound.playAt("random.explode", ex, ey, ez, 1f, 1f);
        Random jitter = new Random(Double.doubleToLongBits(ex) * 341873128712L
                ^ Double.doubleToLongBits(ez) * 132897987541L ^ Double.doubleToLongBits(ey));
        int r = (int) Math.ceil(power + 0.6);
        int cx = MathUtil.floor(ex);
        int cy = MathUtil.floor(ey);
        int cz = MathUtil.floor(ez);
        for (int bx = cx - r; bx <= cx + r; bx++) {
            for (int by = cy - r; by <= cy + r; by++) {
                for (int bz = cz - r; bz <= cz + r; bz++) {
                    double dx = bx + 0.5 - ex;
                    double dy = by + 0.5 - ey;
                    double dz = bz + 0.5 - ez;
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist > power + jitter.nextDouble() * 0.6) {
                        continue;
                    }
                    Block block = getBlock(bx, by, bz);
                    if (block.id == BlockRegistry.AIR || block.unbreakable() || block.liquid) {
                        continue;
                    }
                    setBlock(bx, by, bz, BlockRegistry.AIR);
                }
            }
        }

        double range = power * 2;
        for (Mob mob : mobs) {
            if (mob != source) {
                explosionHurt(mob, ex, ey, ez, power, range);
            }
        }
        if (player != null) {
            explosionHurt(player, ex, ey, ez, power, range);
        }
        flushSpawns();
    }

    private void explosionHurt(LivingEntity entity, double ex, double ey, double ez,
                               float power, double range) {
        double dx = entity.x - ex;
        double dy = entity.y + entity.height / 2 - ey;
        double dz = entity.z - ez;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist >= range) {
            return;
        }
        int damage = (int) Math.round((1.0 - dist / range) * power * 7);
        entity.hurt(damage, ex, ez);
    }

    public static long chunkKey(int chunkX, int chunkZ) {
        return (chunkX & 0xFFFFFFFFL) | ((long) chunkZ << 32);
    }

    public Chunk getChunk(int chunkX, int chunkZ) {
        return chunks.get(chunkKey(chunkX, chunkZ));
    }

    public Collection<Chunk> loadedChunks() {
        return chunks.values();
    }

    public int getBlockId(int x, int y, int z) {
        if (y < 0 || y >= Chunk.HEIGHT) {
            return BlockRegistry.AIR;
        }
        Chunk chunk = getChunk(x >> 4, z >> 4);
        if (chunk == null) {
            return BlockRegistry.AIR;
        }
        return chunk.getBlockId(x & 15, y, z & 15);
    }

    public Block getBlock(int x, int y, int z) {
        return BlockRegistry.get(getBlockId(x, y, z));
    }

    public void setBlock(int x, int y, int z, int id) {
        setBlock(x, y, z, id, 0);
    }

    /** Places a block and its initial metadata in one step. */
    public void setBlock(int x, int y, int z, int id, int meta) {
        if (y < 0 || y >= Chunk.HEIGHT) {
            return;
        }
        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        Block oldBlock = getBlock(x, y, z);
        Chunk chunk = chunks.computeIfAbsent(chunkKey(chunkX, chunkZ), k -> new Chunk(chunkX, chunkZ));
        chunk.setBlockId(x & 15, y, z & 15, id);
        chunk.setMetadata(x & 15, y, z & 15, meta);
        chunk.dirty = true;

        BlockPos pos = new BlockPos(x, y, z);
        if (BlockRegistry.isRedstoneComponent(id)) {
            redstone.add(pos);
        } else if (BlockRegistry.isRedstoneComponent(oldBlock.id)) {
            redstone.remove(pos);
        }
        if (oldBlock.id == BlockRegistry.COMMAND_BLOCK && id != BlockRegistry.COMMAND_BLOCK) {
            commandBlocks.remove(pos);
        }
        if (id == BlockRegistry.WHEAT_CROP) {
            crops.add(pos);
        } else if (oldBlock.id == BlockRegistry.WHEAT_CROP) {
            crops.remove(pos);
        }

        int lx = x & 15;
        int lz = z & 15;
        if (lx == 0) markDirty(chunkX - 1, chunkZ);
        if (lx == 15) markDirty(chunkX + 1, chunkZ);
        if (lz == 0) markDirty(chunkX, chunkZ - 1);
        if (lz == 15) markDirty(chunkX, chunkZ + 1);

        lightEngine.onBlockChanged(this, x, y, z, oldBlock, BlockRegistry.get(id));
    }

    public int getMeta(int x, int y, int z) {
        Chunk chunk = getChunk(x >> 4, z >> 4);
        return chunk == null ? 0 : chunk.getMetadata(x & 15, y, z & 15);
    }

    /** Sets metadata without changing the block id (e.g. wire power level). */
    public void setMeta(int x, int y, int z, int value) {
        Chunk chunk = getChunk(x >> 4, z >> 4);
        if (chunk != null) {
            chunk.setMetadata(x & 15, y, z & 15, value);
        }
    }

    /** Snapshot of every redstone component position; safe to mutate during. */
    public java.util.List<int[]> redstonePositions() {
        java.util.List<int[]> out = new ArrayList<>(redstone.size());
        for (BlockPos p : redstone) {
            out.add(new int[]{p.x(), p.y(), p.z()});
        }
        return out;
    }

    /** Drops a stale redstone entry (block changed or chunk unloaded). */
    public void forgetRedstone(int x, int y, int z) {
        redstone.remove(new BlockPos(x, y, z));
    }

    /** Re-registers a redstone component (used after loading a chunk). */
    public void registerRedstone(int x, int y, int z) {
        redstone.add(new BlockPos(x, y, z));
    }

    /** Advances the redstone simulation one redstone tick. */
    public void tickRedstone() {
        redstoneEngine.tick(this);
    }

    /** Sky light 0-15 at this position; open sky above the world is 15. */
    public int getSkyLight(int x, int y, int z) {
        if (y < 0) {
            return 0;
        }
        if (y >= Chunk.HEIGHT) {
            return dimension.hasSky ? 15 : 0;
        }
        Chunk chunk = getChunk(x >> 4, z >> 4);
        if (chunk != null) {
            return chunk.getSkyLight(x & 15, y, z & 15);
        }
        // Treat the ungenerated frontier as open sky only where a sky exists,
        // so enclosed dimensions (Nether, End) don't leak daylight at the edge.
        return dimension.hasSky ? 15 : 0;
    }

    /** Block light 0-15 at this position. */
    public int getBlockLight(int x, int y, int z) {
        if (y < 0 || y >= Chunk.HEIGHT) {
            return 0;
        }
        Chunk chunk = getChunk(x >> 4, z >> 4);
        return chunk == null ? 0 : chunk.getBlockLight(x & 15, y, z & 15);
    }

    /** Writes sky light into the owning chunk (if loaded) and flags a remesh. */
    public void setSkyLightAt(int x, int y, int z, int level) {
        if (y < 0 || y >= Chunk.HEIGHT) {
            return;
        }
        Chunk chunk = getChunk(x >> 4, z >> 4);
        if (chunk != null && chunk.setSkyLight(x & 15, y, z & 15, level)) {
            chunk.dirty = true;
        }
    }

    /** Writes block light into the owning chunk (if loaded) and flags a remesh. */
    public void setBlockLightAt(int x, int y, int z, int level) {
        if (y < 0 || y >= Chunk.HEIGHT) {
            return;
        }
        Chunk chunk = getChunk(x >> 4, z >> 4);
        if (chunk != null && chunk.setBlockLight(x & 15, y, z & 15, level)) {
            chunk.dirty = true;
        }
    }

    private void markDirty(int chunkX, int chunkZ) {
        Chunk chunk = getChunk(chunkX, chunkZ);
        if (chunk != null) {
            chunk.dirty = true;
        }
    }

    /** Flags every loaded chunk for a remesh (e.g. after switching dimension). */
    public void markAllChunksDirty() {
        for (Chunk chunk : chunks.values()) {
            chunk.dirty = true;
        }
    }

    /** Highest solid block y at (x, z), or -1 if the column is empty. */
    public int topSolidY(int x, int z) {
        for (int y = Chunk.HEIGHT - 1; y >= 0; y--) {
            if (BlockRegistry.get(getBlockId(x, y, z)).solid) {
                return y;
            }
        }
        return -1;
    }

    /**
     * Generates missing chunks within {@code radius} chunks of the given
     * position (nearest first, up to {@code generateBudget} per call) and
     * unloads chunks beyond radius + 2.
     */
    public void ensureChunksAround(double px, double pz, int radius, int generateBudget) {
        int centerX = MathUtil.floor(px) >> 4;
        int centerZ = MathUtil.floor(pz) >> 4;
        generateMissing(centerX, centerZ, radius, generateBudget);

        int unloadDistance = radius + 2;
        Iterator<Map.Entry<Long, Chunk>> it = chunks.entrySet().iterator();
        while (it.hasNext()) {
            Chunk chunk = it.next().getValue();
            int dx = Math.abs(chunk.chunkX - centerX);
            int dz = Math.abs(chunk.chunkZ - centerZ);
            if (Math.max(dx, dz) > unloadDistance) {
                if (store != null) {
                    store.save(chunk);
                }
                it.remove();
            }
        }
    }

    /**
     * Server-side: generate/load missing chunks around a point without
     * unloading anything. With several players sharing one world, unloading on
     * one player's position would evict another's chunks, so the dedicated
     * server keeps everything resident.
     */
    public void generateAround(double px, double pz, int radius, int generateBudget) {
        generateMissing(MathUtil.floor(px) >> 4, MathUtil.floor(pz) >> 4, radius, generateBudget);
    }

    private void generateMissing(int centerX, int centerZ, int radius, int generateBudget) {
        List<int[]> missing = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int cx = centerX + dx;
                int cz = centerZ + dz;
                if (getChunk(cx, cz) == null) {
                    missing.add(new int[]{cx, cz, dx * dx + dz * dz});
                }
            }
        }
        missing.sort((a, b) -> Integer.compare(a[2], b[2]));
        int generated = 0;
        for (int[] entry : missing) {
            if (generated >= generateBudget) {
                break;
            }
            Chunk chunk = store != null ? store.load(entry[0], entry[1]) : null;
            boolean fromDisk = chunk != null;
            if (chunk == null) {
                chunk = new Chunk(entry[0], entry[1]);
                generator.generate(chunk);
            }
            chunks.put(chunkKey(entry[0], entry[1]), chunk);
            lightEngine.lightChunk(this, chunk);
            if (fromDisk) {
                registerChunkRedstone(chunk);
                registerChunkCrops(chunk);
            } else {
                maybeRegisterVillage(entry[0], entry[1]);
                maybeRegisterOutpost(entry[0], entry[1]);
            }
            markDirty(entry[0] - 1, entry[1]);
            markDirty(entry[0] + 1, entry[1]);
            markDirty(entry[0], entry[1] - 1);
            markDirty(entry[0], entry[1] + 1);
            generated++;
        }
    }

    /**
     * Installs a chunk received over the network from raw block/metadata
     * arrays, lights it and registers its redstone. Client-side mirror of a
     * generated chunk.
     */
    public void putNetworkChunk(int chunkX, int chunkZ, byte[] blocks, byte[] meta) {
        Chunk chunk = new Chunk(chunkX, chunkZ);
        chunk.loadFrom(blocks, meta);
        chunks.put(chunkKey(chunkX, chunkZ), chunk);
        lightEngine.lightChunk(this, chunk);
        registerChunkRedstone(chunk);
        registerChunkCrops(chunk);
        markDirty(chunkX - 1, chunkZ);
        markDirty(chunkX + 1, chunkZ);
        markDirty(chunkX, chunkZ - 1);
        markDirty(chunkX, chunkZ + 1);
    }

    /** Drops a chunk the server told the client to unload. */
    public void removeChunk(int chunkX, int chunkZ) {
        chunks.remove(chunkKey(chunkX, chunkZ));
    }

    public record RayHit(int x, int y, int z, Direction face, double t) {
    }

    /**
     * Voxel traversal (Amanatides &amp; Woo). Returns the first solid,
     * non-liquid block hit, or null. The face is the side of the hit block
     * the ray entered through.
     */
    public RayHit raycast(double ox, double oy, double oz, double dx, double dy, double dz, double maxDistance) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-9) {
            return null;
        }
        dx /= len;
        dy /= len;
        dz /= len;

        int x = MathUtil.floor(ox);
        int y = MathUtil.floor(oy);
        int z = MathUtil.floor(oz);

        int stepX = dx > 0 ? 1 : -1;
        int stepY = dy > 0 ? 1 : -1;
        int stepZ = dz > 0 ? 1 : -1;

        double tMaxX = dx == 0 ? Double.POSITIVE_INFINITY : (stepX > 0 ? x + 1 - ox : ox - x) / Math.abs(dx);
        double tMaxY = dy == 0 ? Double.POSITIVE_INFINITY : (stepY > 0 ? y + 1 - oy : oy - y) / Math.abs(dy);
        double tMaxZ = dz == 0 ? Double.POSITIVE_INFINITY : (stepZ > 0 ? z + 1 - oz : oz - z) / Math.abs(dz);

        double tDeltaX = dx == 0 ? Double.POSITIVE_INFINITY : 1 / Math.abs(dx);
        double tDeltaY = dy == 0 ? Double.POSITIVE_INFINITY : 1 / Math.abs(dy);
        double tDeltaZ = dz == 0 ? Double.POSITIVE_INFINITY : 1 / Math.abs(dz);

        Direction face = null;
        double t = 0;
        while (t <= maxDistance) {
            if (face != null) {
                Block block = getBlock(x, y, z);
                if (block.solid && !block.liquid) {
                    return new RayHit(x, y, z, face, t);
                }
            }
            if (tMaxX <= tMaxY && tMaxX <= tMaxZ) {
                t = tMaxX;
                tMaxX += tDeltaX;
                x += stepX;
                face = stepX > 0 ? Direction.WEST : Direction.EAST;
            } else if (tMaxY <= tMaxZ) {
                t = tMaxY;
                tMaxY += tDeltaY;
                y += stepY;
                face = stepY > 0 ? Direction.DOWN : Direction.UP;
            } else {
                t = tMaxZ;
                tMaxZ += tDeltaZ;
                z += stepZ;
                face = stepZ > 0 ? Direction.NORTH : Direction.SOUTH;
            }
        }
        return null;
    }
}
