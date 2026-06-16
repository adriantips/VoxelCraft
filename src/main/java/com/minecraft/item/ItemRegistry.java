package com.minecraft.item;

import com.minecraft.block.Block;
import com.minecraft.texture.TextureAtlas;
import com.minecraft.world.BlockRegistry;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * All non-block item definitions. Ids follow Beta 1.7.3 so future save data
 * stays meaningful. Ids below 256 are blocks and resolve through
 * {@link BlockRegistry}.
 */
public final class ItemRegistry {

    public static final int BLOCK_ID_LIMIT = 256;

    public static final int IRON_SHOVEL = 256;
    public static final int IRON_PICKAXE = 257;
    public static final int IRON_AXE = 258;
    public static final int FLINT_AND_STEEL = 259;
    public static final int COAL = 263;
    public static final int DIAMOND = 264;
    public static final int IRON_INGOT = 265;
    public static final int GOLD_INGOT = 266;
    public static final int IRON_SWORD = 267;
    public static final int WOODEN_SWORD = 268;
    public static final int WOODEN_SHOVEL = 269;
    public static final int WOODEN_PICKAXE = 270;
    public static final int WOODEN_AXE = 271;
    public static final int STONE_SWORD = 272;
    public static final int STONE_SHOVEL = 273;
    public static final int STONE_PICKAXE = 274;
    public static final int STONE_AXE = 275;
    public static final int DIAMOND_SWORD = 276;
    public static final int DIAMOND_SHOVEL = 277;
    public static final int DIAMOND_PICKAXE = 278;
    public static final int DIAMOND_AXE = 279;
    public static final int STICK = 280;
    public static final int GOLD_SWORD = 283;
    public static final int GOLD_SHOVEL = 284;
    public static final int GOLD_PICKAXE = 285;
    public static final int GOLD_AXE = 286;
    public static final int WOODEN_HOE = 290;
    public static final int STONE_HOE = 291;
    public static final int IRON_HOE = 292;
    public static final int DIAMOND_HOE = 293;
    public static final int GOLD_HOE = 294;
    public static final int REDSTONE_DUST = 331;
    // Mob drops (Beta-era ids).
    public static final int FEATHER = 288;
    public static final int RAW_PORKCHOP = 319;
    public static final int LEATHER = 334;
    public static final int EGG = 344;
    public static final int RAW_BEEF = 363;
    public static final int RAW_CHICKEN = 365;
    public static final int ROTTEN_FLESH = 367;
    public static final int RAW_MUTTON = 423;
    // Farming.
    public static final int SEEDS = 295;
    public static final int WHEAT = 296;
    // Food.
    public static final int BREAD = 297;
    public static final int COOKED_PORKCHOP = 320;
    public static final int COOKED_BEEF = 364;
    public static final int COOKED_CHICKEN = 366;
    public static final int COOKED_MUTTON = 424;
    public static final int RAW_COD = 349;
    public static final int COOKED_COD = 350;
    public static final int RAW_SALMON = 460;
    public static final int COOKED_SALMON = 463;
    // Bed (placeable item; stacks to 1).
    public static final int BED = 355;
    // Wooden door (placeable item that builds the two-tall door block).
    public static final int WOODEN_DOOR = 324;
    // Enchanting.
    public static final int BOOK = 340;
    public static final int ENCHANTED_BOOK = 403;
    public static final int LAPIS = 351;
    // Village & trade items (Beta ids where they exist).
    public static final int APPLE = 260;
    public static final int IRON_HELMET = 306;
    public static final int IRON_CHESTPLATE = 307;
    public static final int IRON_BOOTS = 309;
    public static final int DIAMOND_CHESTPLATE = 311;
    public static final int FLINT = 318;
    public static final int GOLDEN_APPLE = 322;
    public static final int SADDLE = 329;
    public static final int PAPER = 339;
    public static final int COOKIE = 357;
    public static final int ENDER_PEARL = 368;
    public static final int POTION_WEAKNESS = 373;
    public static final int EMERALD = 388;
    public static final int CARROT = 391;
    public static final int POTATO = 392;
    public static final int NAME_TAG = 421;
    public static final int OMINOUS_BANNER = 425;
    public static final int OAK_SAPLING = 480;

    private static final Item[] ITEMS = new Item[512];

    static {
        register(new Item(STICK, "Stick", TextureAtlas.TILE_STICK));
        register(new Item(FLINT_AND_STEEL, "Flint and Steel",
                TextureAtlas.TILE_FLINT_AND_STEEL, 1, ToolType.NONE, null));
        register(new Item(COAL, "Coal", TextureAtlas.TILE_COAL));
        register(new Item(DIAMOND, "Diamond", TextureAtlas.TILE_DIAMOND));
        register(new Item(IRON_INGOT, "Iron Ingot", TextureAtlas.TILE_IRON_INGOT));
        register(new Item(GOLD_INGOT, "Gold Ingot", TextureAtlas.TILE_GOLD_INGOT));
        register(new Item(REDSTONE_DUST, "Redstone Dust", TextureAtlas.TILE_REDSTONE_DUST));

        // Mob drops (edible/material; eating is not yet wired up).
        register(new Item(RAW_PORKCHOP, "Raw Porkchop", TextureAtlas.TILE_RAW_PORKCHOP));
        register(new Item(RAW_BEEF, "Raw Beef", TextureAtlas.TILE_RAW_BEEF));
        register(new Item(RAW_CHICKEN, "Raw Chicken", TextureAtlas.TILE_RAW_CHICKEN));
        register(new Item(RAW_MUTTON, "Raw Mutton", TextureAtlas.TILE_RAW_MUTTON));
        register(new Item(ROTTEN_FLESH, "Rotten Flesh", TextureAtlas.TILE_ROTTEN_FLESH));
        register(new Item(LEATHER, "Leather", TextureAtlas.TILE_LEATHER));
        register(new Item(FEATHER, "Feather", TextureAtlas.TILE_FEATHER));
        register(new Item(EGG, "Egg", TextureAtlas.TILE_EGG, 16, ToolType.NONE, null));

        // Farming items.
        register(new Item(SEEDS, "Seeds", TextureAtlas.TILE_SEEDS));
        register(new Item(WHEAT, "Wheat", TextureAtlas.TILE_WHEAT));

        // Food items (edible; see Foods for hunger/saturation values).
        register(new Item(BREAD, "Bread", TextureAtlas.TILE_BREAD));
        register(new Item(COOKED_BEEF, "Steak", TextureAtlas.TILE_COOKED_BEEF));
        register(new Item(COOKED_PORKCHOP, "Cooked Porkchop", TextureAtlas.TILE_COOKED_PORKCHOP));
        register(new Item(COOKED_CHICKEN, "Cooked Chicken", TextureAtlas.TILE_COOKED_CHICKEN));
        register(new Item(COOKED_MUTTON, "Cooked Mutton", TextureAtlas.TILE_COOKED_MUTTON));
        register(new Item(RAW_COD, "Raw Cod", TextureAtlas.TILE_RAW_COD));
        register(new Item(COOKED_COD, "Cooked Cod", TextureAtlas.TILE_COOKED_COD));
        register(new Item(RAW_SALMON, "Raw Salmon", TextureAtlas.TILE_RAW_SALMON));
        register(new Item(COOKED_SALMON, "Cooked Salmon", TextureAtlas.TILE_COOKED_SALMON));

        // Bed: an item that places the two-part bed block.
        register(new Item(BED, "Bed", TextureAtlas.TILE_BED_ITEM, 1, ToolType.NONE, null));
        // Wooden door: an item that places the two-tall door block.
        register(new Item(WOODEN_DOOR, "Wooden Door", TextureAtlas.TILE_DOOR_ITEM));

        // Enchanting materials. Enchanted books carry NBT, so they stack to 1.
        register(new Item(BOOK, "Book", TextureAtlas.TILE_BOOK));
        register(new Item(ENCHANTED_BOOK, "Enchanted Book",
                TextureAtlas.TILE_ENCHANTED_BOOK, 1, ToolType.NONE, null));
        register(new Item(LAPIS, "Lapis Lazuli", TextureAtlas.TILE_LAPIS));

        // Village & trade items. Emerald is the villager currency.
        register(new Item(EMERALD, "Emerald", TextureAtlas.TILE_EMERALD));
        register(new Item(PAPER, "Paper", TextureAtlas.TILE_PAPER));
        register(new Item(APPLE, "Apple", TextureAtlas.TILE_APPLE));
        register(new Item(CARROT, "Carrot", TextureAtlas.TILE_CARROT));
        register(new Item(POTATO, "Potato", TextureAtlas.TILE_POTATO));
        register(new Item(COOKIE, "Cookie", TextureAtlas.TILE_COOKIE));
        register(new Item(GOLDEN_APPLE, "Golden Apple", TextureAtlas.TILE_GOLDEN_APPLE));
        register(new Item(FLINT, "Flint", TextureAtlas.TILE_FLINT));
        register(new Item(ENDER_PEARL, "Ender Pearl", TextureAtlas.TILE_ENDER_PEARL, 16, ToolType.NONE, null));
        register(new Item(SADDLE, "Saddle", TextureAtlas.TILE_SADDLE, 1, ToolType.NONE, null));
        register(new Item(OAK_SAPLING, "Oak Sapling", TextureAtlas.TILE_OAK_SAPLING));
        register(new Item(NAME_TAG, "Name Tag", TextureAtlas.TILE_NAME_TAG, 1, ToolType.NONE, null));
        register(new Item(OMINOUS_BANNER, "Ominous Banner", TextureAtlas.TILE_OMINOUS_BANNER, 1, ToolType.NONE, null));
        register(new Item(POTION_WEAKNESS, "Splash Potion of Weakness",
                TextureAtlas.TILE_POTION, 1, ToolType.NONE, null));
        // Armor: four wearable pieces per tier, generated from the
        // ArmorMaterial table. Worn in the inventory's armor slots; protection
        // is applied in Player.absorbDamage. Legacy id constants (IRON_HELMET,
        // DIAMOND_CHESTPLATE, ...) still resolve to the matching generated item.
        for (ArmorMaterial material : ArmorMaterial.values()) {
            for (ArmorType type : ArmorType.values()) {
                register(new Item(material.id(type), material.displayName(type),
                        TextureAtlas.tileForArmor(material, type), material, type));
            }
        }

        registerToolSet("Wooden", ToolTier.WOOD, 0,
                WOODEN_PICKAXE, WOODEN_AXE, WOODEN_SHOVEL, WOODEN_SWORD, WOODEN_HOE);
        registerToolSet("Stone", ToolTier.STONE, 1,
                STONE_PICKAXE, STONE_AXE, STONE_SHOVEL, STONE_SWORD, STONE_HOE);
        registerToolSet("Iron", ToolTier.IRON, 2,
                IRON_PICKAXE, IRON_AXE, IRON_SHOVEL, IRON_SWORD, IRON_HOE);
        registerToolSet("Diamond", ToolTier.DIAMOND, 3,
                DIAMOND_PICKAXE, DIAMOND_AXE, DIAMOND_SHOVEL, DIAMOND_SWORD, DIAMOND_HOE);
        registerToolSet("Gold", ToolTier.GOLD, 4,
                GOLD_PICKAXE, GOLD_AXE, GOLD_SHOVEL, GOLD_SWORD, GOLD_HOE);
    }

    private ItemRegistry() {
    }

    private static void register(Item item) {
        ITEMS[item.id] = item;
    }

    // ---- Mod registration ----------------------------------------------------

    /** Numeric ids registered by mods, so a hot reload can free them again. */
    private static final Set<Integer> MOD_IDS = new LinkedHashSet<>();

    /**
     * Lowest free item id in [256, {@code ITEMS.length}).
     *
     * @throws IllegalStateException when no id is free
     */
    public static synchronized int allocId() {
        for (int id = BLOCK_ID_LIMIT; id < ITEMS.length; id++) {
            if (ITEMS[id] == null) {
                return id;
            }
        }
        throw new IllegalStateException("No free item id (all in use)");
    }

    /**
     * Installs a mod item at its (already-allocated) id.
     *
     * @throws IllegalStateException if the id is occupied by a non-mod item
     */
    public static synchronized Item registerDynamic(Item item) {
        if (ITEMS[item.id] != null && !MOD_IDS.contains(item.id)) {
            throw new IllegalStateException("Item id " + item.id + " already in use");
        }
        ITEMS[item.id] = item;
        MOD_IDS.add(item.id);
        return item;
    }

    /** Removes every mod item, freeing their ids (used by hot reload). */
    public static synchronized void clearDynamic() {
        for (int id : MOD_IDS) {
            ITEMS[id] = null;
        }
        MOD_IDS.clear();
    }

    /**
     * Tool sprites sit at TILE_TOOLS_BASE + tierRow*5, ordered
     * pickaxe, axe, shovel, sword, hoe within each row.
     */
    private static void registerToolSet(String prefix, ToolTier tier, int tierRow,
                                        int pickaxe, int axe, int shovel, int sword, int hoe) {
        int base = TextureAtlas.TILE_TOOLS_BASE + tierRow * 5;
        register(new Item(pickaxe, prefix + " Pickaxe", base, 1, ToolType.PICKAXE, tier));
        register(new Item(axe, prefix + " Axe", base + 1, 1, ToolType.AXE, tier));
        register(new Item(shovel, prefix + " Shovel", base + 2, 1, ToolType.SHOVEL, tier));
        register(new Item(sword, prefix + " Sword", base + 3, 1, ToolType.SWORD, tier));
        register(new Item(hoe, prefix + " Hoe", base + 4, 1, ToolType.HOE, tier));
    }

    public static boolean isBlock(int id) {
        return id >= 0 && id < BLOCK_ID_LIMIT;
    }

    /** The item definition, or null for block ids and unregistered ids. */
    public static Item get(int id) {
        if (id < 0 || id >= ITEMS.length) {
            return null;
        }
        return ITEMS[id];
    }

    public static String name(int id) {
        if (isBlock(id)) {
            return BlockRegistry.get(id).name;
        }
        Item item = get(id);
        return item == null ? "Unknown" : item.name;
    }

    public static int maxStack(int id) {
        if (isBlock(id)) {
            return 64;
        }
        Item item = get(id);
        return item == null ? 64 : item.maxStack;
    }

    /**
     * Resolves an item by numeric id or display name (case- and
     * space/underscore-insensitive), as used by the {@code /give} command.
     *
     * @return the id, or -1 if nothing matches
     */
    public static int idByName(String query) {
        if (query == null || query.isEmpty()) {
            return -1;
        }
        try {
            int id = Integer.parseInt(query.trim());
            if (isBlock(id)) {
                return id != 0 && BlockRegistry.get(id).id == id ? id : -1;
            }
            return get(id) != null ? id : -1;
        } catch (NumberFormatException ignored) {
            // fall through to name lookup
        }
        String norm = normalize(query);
        for (int id = 1; id < BLOCK_ID_LIMIT; id++) {
            Block block = BlockRegistry.get(id);
            if (block.id == id && normalize(block.name).equals(norm)) {
                return id;
            }
        }
        for (int id = 0; id < ITEMS.length; id++) {
            if (ITEMS[id] != null && normalize(ITEMS[id].name).equals(norm)) {
                return id;
            }
        }
        return -1;
    }

    private static String normalize(String s) {
        return s.toLowerCase().replace('_', ' ').trim();
    }
}
