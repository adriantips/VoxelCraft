package com.minecraft.world;

import com.minecraft.entity.Player;
import com.minecraft.entity.mob.IronGolem;
import com.minecraft.entity.mob.Villager;
import com.minecraft.item.Inventory;
import com.minecraft.item.ItemStack;
import com.minecraft.util.BlockPos;
import com.minecraft.village.VillagerProfession;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Persists a world to disk in the {@link NbtCompound} binary format. Chunks
 * are stored one file per chunk under a per-dimension folder
 * ({@code <root>/<dim>/c.<x>.<z>.dat}); world metadata and the player live in
 * {@code <root>/level.dat}. All files are gzip-compressed.
 */
public class SaveLoad {

    private final File root;

    public SaveLoad(File root) {
        this.root = root;
    }

    public boolean hasSave() {
        return levelFile().isFile();
    }

    /** A chunk store bound to one dimension's folder. */
    public World.ChunkStore storeFor(Dimension dimension) {
        File dir = new File(root, dimension.name().toLowerCase());
        return new World.ChunkStore() {
            @Override
            public Chunk load(int chunkX, int chunkZ) {
                return loadChunk(dir, chunkX, chunkZ);
            }

            @Override
            public void save(Chunk chunk) {
                saveChunk(dir, chunk);
            }
        };
    }

    private static File chunkFile(File dir, int chunkX, int chunkZ) {
        return new File(dir, "c." + chunkX + "." + chunkZ + ".dat");
    }

    private void saveChunk(File dir, Chunk chunk) {
        NbtCompound tag = new NbtCompound();
        tag.putInt("x", chunk.chunkX);
        tag.putInt("z", chunk.chunkZ);
        tag.putByteArray("blocks", chunk.blockArray());
        tag.putByteArray("meta", chunk.metadataArray());
        writeCompound(chunkFile(dir, chunk.chunkX, chunk.chunkZ), tag);
    }

    private Chunk loadChunk(File dir, int chunkX, int chunkZ) {
        File file = chunkFile(dir, chunkX, chunkZ);
        if (!file.isFile()) {
            return null;
        }
        NbtCompound tag = readCompound(file);
        Chunk chunk = new Chunk(chunkX, chunkZ);
        chunk.loadFrom(tag.getByteArray("blocks"), tag.getByteArray("meta"));
        return chunk;
    }

    private File levelFile() {
        return new File(root, "level.dat");
    }

    /** Writes world metadata and the player into level.dat. */
    public void saveLevel(long seed, double spawnX, double spawnZ,
                          Player player, Map<Dimension, World> worlds) {
        NbtCompound level = new NbtCompound();
        level.putLong("seed", seed);
        level.putDouble("spawnX", spawnX);
        level.putDouble("spawnZ", spawnZ);

        NbtCompound times = new NbtCompound();
        for (Map.Entry<Dimension, World> entry : worlds.entrySet()) {
            times.putLong(entry.getKey().name(), entry.getValue().time());
        }
        level.putCompound("times", times);
        level.putCompound("player", writePlayer(player));
        World overworld = worlds.get(Dimension.OVERWORLD);
        if (overworld != null) {
            level.putInt("weatherState", overworld.weatherState().ordinal());
            level.putInt("weatherDuration", overworld.weatherDuration());
            if (!overworld.villages().isEmpty()) {
                level.putList("villages", writeVillages(overworld));
            }
        }
        writeCompound(levelFile(), level);
    }

    private static List<NbtCompound> writeVillages(World overworld) {
        List<NbtCompound> out = new ArrayList<>();
        for (VillageData village : overworld.villages()) {
            NbtCompound tag = new NbtCompound();
            tag.putInt("scx", village.superchunkX);
            tag.putInt("scz", village.superchunkZ);
            tag.putInt("cx", village.centerX);
            tag.putInt("cy", village.centerY);
            tag.putInt("cz", village.centerZ);
            tag.putInt("radius", village.radius);
            tag.putByte("abandoned", (byte) (village.abandoned ? 1 : 0));
            tag.putByte("looted", (byte) (village.chestLooted ? 1 : 0));
            tag.putList("beds", writePosList(village.beds));
            if (village.chestPos != null) {
                tag.putIntArray("chest", village.chestPos);
            }
            List<NbtCompound> ws = new ArrayList<>();
            for (int[] w : village.workstations) {
                NbtCompound c = new NbtCompound();
                c.putIntArray("p", w);
                ws.add(c);
            }
            tag.putList("workstations", ws);
            List<NbtCompound> villagers = new ArrayList<>();
            for (Villager v : village.villagers) {
                if (v.removed || v.health <= 0) {
                    continue;
                }
                NbtCompound c = new NbtCompound();
                c.putInt("prof", v.profession().ordinal());
                c.putInt("rep", v.reputation());
                c.putDouble("x", v.x);
                c.putDouble("y", v.y);
                c.putDouble("z", v.z);
                villagers.add(c);
            }
            tag.putList("villagers", villagers);
            tag.putByte("golem", (byte) (village.golem != null && !village.golem.removed ? 1 : 0));
            if (village.golem != null && !village.golem.removed) {
                tag.putDouble("gx", village.golem.x);
                tag.putDouble("gy", village.golem.y);
                tag.putDouble("gz", village.golem.z);
            }
            out.add(tag);
        }
        return out;
    }

    private static List<NbtCompound> writePosList(List<BlockPos> positions) {
        List<NbtCompound> out = new ArrayList<>();
        for (BlockPos p : positions) {
            NbtCompound c = new NbtCompound();
            c.putIntArray("p", new int[]{p.x(), p.y(), p.z()});
            out.add(c);
        }
        return out;
    }

    /** Rebuilds villages from a save, respawning their villagers and golem. */
    public void applyVillages(List<NbtCompound> tags, World overworld) {
        for (NbtCompound tag : tags) {
            VillageData village = new VillageData(tag.getInt("scx"), tag.getInt("scz"));
            village.centerX = tag.getInt("cx");
            village.centerY = tag.getInt("cy");
            village.centerZ = tag.getInt("cz");
            village.radius = tag.getInt("radius");
            village.abandoned = tag.getByte("abandoned") != 0;
            village.chestLooted = tag.getByte("looted") != 0;
            for (NbtCompound c : tag.getList("beds")) {
                int[] p = c.getIntArray("p");
                if (p.length == 3) {
                    village.beds.add(new BlockPos(p[0], p[1], p[2]));
                }
            }
            for (NbtCompound c : tag.getList("workstations")) {
                int[] p = c.getIntArray("p");
                if (p.length == 4) {
                    village.workstations.add(p);
                }
            }
            if (tag.contains("chest")) {
                village.chestPos = tag.getIntArray("chest");
            }
            BlockPos center = new BlockPos(village.centerX, village.centerY, village.centerZ);
            int bedIndex = 0;
            VillagerProfession[] professions = VillagerProfession.values();
            for (NbtCompound c : tag.getList("villagers")) {
                VillagerProfession prof = professions[Math.floorMod(c.getInt("prof"), professions.length)];
                Villager v = new Villager(overworld, c.getDouble("x"), c.getDouble("y"), c.getDouble("z"), prof);
                v.addReputation(c.getInt("rep"));
                v.villageCenter = center;
                if (!village.beds.isEmpty()) {
                    v.home = village.beds.get(bedIndex++ % village.beds.size());
                }
                v.workstation = workstationFor(village, prof);
                overworld.spawnMob(v);
                village.villagers.add(v);
            }
            if (tag.getByte("golem") != 0) {
                IronGolem golem = new IronGolem(overworld, tag.getDouble("gx"),
                        tag.getDouble("gy"), tag.getDouble("gz"));
                golem.villageCenter = center;
                overworld.spawnMob(golem);
                village.golem = golem;
            }
            overworld.addVillage(village);
        }
    }

    private static BlockPos workstationFor(VillageData village, VillagerProfession prof) {
        for (int[] w : village.workstations) {
            if (VillagerProfession.forWorkstation(w[3]) == prof) {
                return new BlockPos(w[0], w[1], w[2]);
            }
        }
        return null;
    }

    private NbtCompound writePlayer(Player player) {
        NbtCompound tag = new NbtCompound();
        tag.putString("dim", player.world.dimension.name());
        tag.putDouble("x", player.x);
        tag.putDouble("y", player.y);
        tag.putDouble("z", player.z);
        tag.putFloat("yaw", player.yaw);
        tag.putFloat("pitch", player.pitch);
        tag.putInt("health", player.health);
        tag.putInt("hunger", player.hunger);
        tag.putFloat("saturation", player.saturation);
        tag.putInt("selected", player.selectedSlot);
        tag.putInt("gamemode", player.gameMode.ordinal());
        tag.putByte("flying", (byte) (player.flying ? 1 : 0));
        tag.putByte("hasSpawn", (byte) (player.hasSpawn ? 1 : 0));
        tag.putInt("spawnX", player.spawnX);
        tag.putInt("spawnY", player.spawnY);
        tag.putInt("spawnZ", player.spawnZ);
        tag.putInt("xp", player.xpTotal);

        Inventory inventory = player.inventory;
        tag.putList("items", writeSlots(slot -> inventory.get(slot)));
        tag.putList("otherItems", writeSlots(slot -> player.otherInventory()[slot]));

        List<NbtCompound> armorTags = new ArrayList<>();
        for (int i = 0; i < Inventory.ARMOR_SLOTS; i++) {
            ItemStack stack = inventory.getArmor(i);
            if (stack.isEmpty()) {
                continue;
            }
            NbtCompound item = new NbtCompound();
            item.putInt("slot", i);
            item.putInt("id", stack.id());
            item.putInt("count", stack.count());
            item.putInt("damage", stack.damage());
            armorTags.add(item);
        }
        tag.putList("armor", armorTags);

        java.util.Set<Integer> unlocked = player.unlockedRecipes();
        int[] recipeIds = new int[unlocked.size()];
        int ri = 0;
        for (int id : unlocked) {
            recipeIds[ri++] = id;
        }
        tag.putIntArray("recipes", recipeIds);
        return tag;
    }

    /** Serializes a 36-slot inventory view, skipping empties. */
    private static List<NbtCompound> writeSlots(java.util.function.IntFunction<ItemStack> source) {
        List<NbtCompound> items = new ArrayList<>();
        for (int slot = 0; slot < Inventory.SIZE; slot++) {
            ItemStack stack = source.apply(slot);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            NbtCompound item = new NbtCompound();
            item.putInt("slot", slot);
            item.putInt("id", stack.id());
            item.putInt("count", stack.count());
            item.putInt("damage", stack.damage());
            items.add(item);
        }
        return items;
    }

    /** Reads level.dat, or returns null when there is no save. */
    public LevelData loadLevel() {
        if (!hasSave()) {
            return null;
        }
        NbtCompound level = readCompound(levelFile());
        LevelData data = new LevelData();
        data.seed = level.getLong("seed");
        data.spawnX = level.getDouble("spawnX");
        data.spawnZ = level.getDouble("spawnZ");

        NbtCompound times = level.getCompound("times");
        for (Dimension dimension : Dimension.values()) {
            if (times.contains(dimension.name())) {
                data.times.put(dimension, times.getLong(dimension.name()));
            }
        }
        if (level.contains("weatherState")) {
            data.weatherState = level.getInt("weatherState");
            data.weatherDuration = level.getInt("weatherDuration");
        }

        NbtCompound player = level.getCompound("player");
        data.dimension = parseDimension(player.getString("dim"));
        data.x = player.getDouble("x");
        data.y = player.getDouble("y");
        data.z = player.getDouble("z");
        data.yaw = player.getFloat("yaw");
        data.pitch = player.getFloat("pitch");
        data.health = player.getInt("health");
        if (player.contains("hunger")) {
            data.hunger = player.getInt("hunger");
            data.saturation = player.getFloat("saturation");
        }
        data.selectedSlot = player.getInt("selected");
        data.gameMode = player.getInt("gamemode");
        data.flying = player.getByte("flying") != 0;
        if (player.contains("hasSpawn") && player.getByte("hasSpawn") != 0) {
            data.hasSpawn = true;
            data.bedSpawnX = player.getInt("spawnX");
            data.bedSpawnY = player.getInt("spawnY");
            data.bedSpawnZ = player.getInt("spawnZ");
        }
        if (player.contains("xp")) {
            data.xpTotal = player.getInt("xp");
        }
        if (player.contains("recipes")) {
            data.recipes = player.getIntArray("recipes");
        }
        readSlots(player.getList("items"), data.inventory);
        readSlots(player.getList("otherItems"), data.otherInventory);
        for (NbtCompound item : player.getList("armor")) {
            int slot = item.getInt("slot");
            if (slot >= 0 && slot < Inventory.ARMOR_SLOTS) {
                data.armor[slot] = new ItemStack(
                        item.getInt("id"), item.getInt("count"), item.getInt("damage"));
            }
        }
        data.villages.addAll(level.getList("villages"));
        return data;
    }

    private static void readSlots(List<NbtCompound> items, ItemStack[] into) {
        for (NbtCompound item : items) {
            int slot = item.getInt("slot");
            if (slot >= 0 && slot < Inventory.SIZE) {
                into[slot] = new ItemStack(
                        item.getInt("id"), item.getInt("count"), item.getInt("damage"));
            }
        }
    }

    private static Dimension parseDimension(String name) {
        for (Dimension dimension : Dimension.values()) {
            if (dimension.name().equals(name)) {
                return dimension;
            }
        }
        return Dimension.OVERWORLD;
    }

    private void writeCompound(File file, NbtCompound tag) {
        File dir = file.getParentFile();
        if (dir != null) {
            dir.mkdirs();
        }
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(
                new BufferedOutputStream(new FileOutputStream(file))))) {
            tag.write(out);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to save " + file, e);
        }
    }

    private NbtCompound readCompound(File file) {
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(
                new BufferedInputStream(new FileInputStream(file))))) {
            return NbtCompound.read(in);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load " + file, e);
        }
    }

    /** Decoded contents of level.dat. */
    public static final class LevelData {
        public long seed;
        public double spawnX;
        public double spawnZ;
        public Dimension dimension = Dimension.OVERWORLD;
        public double x;
        public double y;
        public double z;
        public float yaw;
        public float pitch;
        public int health;
        public int hunger = 20;
        public float saturation = 5f;
        public int selectedSlot;
        public int gameMode;
        public boolean flying;
        public boolean hasSpawn;
        public int bedSpawnX;
        public int bedSpawnY;
        public int bedSpawnZ;
        public int xpTotal;
        public int weatherState;
        public int weatherDuration = 6000;
        public int[] recipes = new int[0];
        public final ItemStack[] inventory = new ItemStack[Inventory.SIZE];
        public final ItemStack[] otherInventory = new ItemStack[Inventory.SIZE];
        public final ItemStack[] armor = new ItemStack[Inventory.ARMOR_SLOTS];
        public final Map<Dimension, Long> times = new EnumMap<>(Dimension.class);
        public final List<NbtCompound> villages = new ArrayList<>();

        public LevelData() {
            for (int i = 0; i < inventory.length; i++) {
                inventory[i] = ItemStack.empty();
                otherInventory[i] = ItemStack.empty();
            }
            for (int i = 0; i < armor.length; i++) {
                armor[i] = ItemStack.empty();
            }
        }
    }
}
