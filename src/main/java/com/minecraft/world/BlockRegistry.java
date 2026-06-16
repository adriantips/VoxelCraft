package com.minecraft.world;

import com.minecraft.block.Block;
import com.minecraft.item.ToolType;
import com.minecraft.texture.TextureAtlas;
import com.minecraft.util.Direction;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * All block definitions. Numeric ids follow Beta-era Minecraft where the
 * block exists there, so save data stays meaningful as more blocks arrive.
 */
public final class BlockRegistry {

    private static final Block[] BLOCKS = new Block[256];

    public static final int AIR = 0;
    public static final int STONE = 1;
    public static final int GRASS = 2;
    public static final int DIRT = 3;
    public static final int COBBLESTONE = 4;
    public static final int PLANKS = 5;
    public static final int BEDROCK = 7;
    public static final int WATER = 9;
    public static final int SAND = 12;
    public static final int GRAVEL = 13;
    public static final int GOLD_ORE = 14;
    public static final int IRON_ORE = 15;
    public static final int COAL_ORE = 16;
    public static final int LOG = 17;
    public static final int LEAVES = 18;
    public static final int GLASS = 20;
    public static final int CRAFTING_TABLE = 58;
    public static final int DIAMOND_ORE = 56;
    public static final int FURNACE = 61;
    public static final int FURNACE_LIT = 62;
    public static final int REDSTONE_ORE = 73;
    public static final int LAVA = 11;
    public static final int OBSIDIAN = 49;
    public static final int NETHERRACK = 87;
    public static final int SOUL_SAND = 88;
    public static final int GLOWSTONE = 89;
    public static final int NETHER_PORTAL = 90;
    public static final int NETHER_BRICK = 112;
    public static final int END_STONE = 121;
    public static final int WOOL = 35;
    public static final int REDSTONE_WIRE = 55;
    public static final int LEVER = 69;
    public static final int REDSTONE_TORCH_OFF = 75;
    public static final int REDSTONE_TORCH = 76;
    public static final int STONE_BUTTON = 77;
    public static final int REDSTONE_LAMP = 123;
    public static final int REDSTONE_LAMP_LIT = 124;
    public static final int REDSTONE_BLOCK = 152;
    public static final int COMMAND_BLOCK = 137;
    public static final int WHEAT_CROP = 59;
    public static final int FARMLAND = 60;
    public static final int BED = 26;
    public static final int BOOKSHELF = 47;
    public static final int ENCHANTING_TABLE = 116;
    public static final int ANVIL = 145;
    // Wooden door: Beta block id 64 is the closed half; the open half reuses a
    // free id (collision differs, so it is a separate block like FURNACE_LIT).
    public static final int WOODEN_DOOR = 64;
    public static final int WOODEN_DOOR_OPEN = 200;
    // Village blocks (Beta ids where they exist, 208+ for newer ones).
    public static final int SANDSTONE = 24;
    public static final int TORCH = 50;
    public static final int CHEST = 54;
    public static final int LADDER = 65;
    public static final int FENCE = 85;
    public static final int PUMPKIN = 86;
    public static final int FENCE_GATE = 107;
    public static final int FENCE_GATE_OPEN = 201;
    public static final int BREWING_STAND = 117;
    public static final int IRON_BLOCK = 42;
    public static final int DIRT_PATH = 208;
    public static final int COMPOSTER = 209;
    public static final int LECTERN = 210;
    public static final int BLAST_FURNACE = 211;
    public static final int SMOKER = 212;
    public static final int HAY_BLOCK = 213;

    // Item ids dropped by ore blocks (Beta values; see ItemRegistry).
    private static final int ITEM_COAL = 263;
    private static final int ITEM_DIAMOND = 264;
    private static final int ITEM_REDSTONE_DUST = 331;
    private static final int ITEM_SEEDS = 295;

    public static final Block AIR_BLOCK =
            register(new Block(AIR, "Air", false, false, false, false, 0, 0, 0));

    static {
        register(new Block(STONE, "Stone", true, true, false, false,
                TextureAtlas.TILE_STONE, TextureAtlas.TILE_STONE, TextureAtlas.TILE_STONE, COBBLESTONE)
                .hardness(1.5f).tool(ToolType.PICKAXE, 0));
        register(new Block(GRASS, "Grass", true, true, false, false,
                TextureAtlas.TILE_GRASS_TOP, TextureAtlas.TILE_DIRT, TextureAtlas.TILE_GRASS_SIDE, DIRT)
                .hardness(0.6f).tool(ToolType.SHOVEL));
        register(new Block(DIRT, "Dirt", TextureAtlas.TILE_DIRT)
                .hardness(0.5f).tool(ToolType.SHOVEL));
        register(new Block(COBBLESTONE, "Cobblestone", TextureAtlas.TILE_COBBLESTONE)
                .hardness(2.0f).tool(ToolType.PICKAXE, 0));
        register(new Block(PLANKS, "Planks", TextureAtlas.TILE_PLANKS)
                .hardness(2.0f).tool(ToolType.AXE));
        register(new Block(BEDROCK, "Bedrock", TextureAtlas.TILE_BEDROCK)
                .hardness(-1f));
        register(new Block(WATER, "Water", false, false, true, false,
                TextureAtlas.TILE_WATER, TextureAtlas.TILE_WATER, TextureAtlas.TILE_WATER)
                .hardness(-1f));
        register(new Block(SAND, "Sand", TextureAtlas.TILE_SAND)
                .hardness(0.5f).tool(ToolType.SHOVEL));
        register(new Block(GRAVEL, "Gravel", TextureAtlas.TILE_GRAVEL)
                .hardness(0.6f).tool(ToolType.SHOVEL));
        register(new Block(GOLD_ORE, "Gold Ore", TextureAtlas.TILE_GOLD_ORE)
                .hardness(3.0f).tool(ToolType.PICKAXE, 2));
        register(new Block(IRON_ORE, "Iron Ore", TextureAtlas.TILE_IRON_ORE)
                .hardness(3.0f).tool(ToolType.PICKAXE, 1));
        register(new Block(COAL_ORE, "Coal Ore", true, true, false, false,
                TextureAtlas.TILE_COAL_ORE, TextureAtlas.TILE_COAL_ORE, TextureAtlas.TILE_COAL_ORE, ITEM_COAL)
                .hardness(3.0f).tool(ToolType.PICKAXE, 0));
        register(new Block(LOG, "Log", true, true, false, false,
                TextureAtlas.TILE_LOG_TOP, TextureAtlas.TILE_LOG_TOP, TextureAtlas.TILE_LOG_SIDE)
                .hardness(2.0f).tool(ToolType.AXE));
        register(new Block(LEAVES, "Leaves", false, true, false, true,
                TextureAtlas.TILE_LEAVES, TextureAtlas.TILE_LEAVES, TextureAtlas.TILE_LEAVES, AIR)
                .hardness(0.2f));
        register(new Block(GLASS, "Glass", false, true, false, false,
                TextureAtlas.TILE_GLASS, TextureAtlas.TILE_GLASS, TextureAtlas.TILE_GLASS, AIR)
                .hardness(0.3f));
        register(new Block(CRAFTING_TABLE, "Crafting Table", true, true, false, false,
                TextureAtlas.TILE_CRAFTING_TABLE_TOP, TextureAtlas.TILE_PLANKS,
                TextureAtlas.TILE_CRAFTING_TABLE_SIDE)
                .faceTile(Direction.NORTH, TextureAtlas.TILE_CRAFTING_TABLE_FRONT)
                .hardness(2.5f).tool(ToolType.AXE));
        register(new Block(FURNACE, "Furnace", true, true, false, false,
                TextureAtlas.TILE_FURNACE_TOP, TextureAtlas.TILE_FURNACE_TOP,
                TextureAtlas.TILE_FURNACE_SIDE)
                .faceTile(Direction.NORTH, TextureAtlas.TILE_FURNACE_FRONT)
                .hardness(3.5f).tool(ToolType.PICKAXE, 0));
        register(new Block(FURNACE_LIT, "Furnace", true, true, false, false,
                TextureAtlas.TILE_FURNACE_TOP, TextureAtlas.TILE_FURNACE_TOP,
                TextureAtlas.TILE_FURNACE_SIDE, FURNACE)
                .faceTile(Direction.NORTH, TextureAtlas.TILE_FURNACE_FRONT_LIT)
                .light(13)
                .hardness(3.5f).tool(ToolType.PICKAXE, 0));
        register(new Block(GLOWSTONE, "Glowstone", TextureAtlas.TILE_GLOWSTONE)
                .light(15).hardness(0.3f));
        register(new Block(LAVA, "Lava", false, false, true, false,
                TextureAtlas.TILE_LAVA, TextureAtlas.TILE_LAVA, TextureAtlas.TILE_LAVA)
                .light(15).hardness(-1f));
        register(new Block(OBSIDIAN, "Obsidian", TextureAtlas.TILE_OBSIDIAN)
                .hardness(50f).tool(ToolType.PICKAXE, 3));
        register(new Block(NETHERRACK, "Netherrack", TextureAtlas.TILE_NETHERRACK)
                .hardness(0.4f).tool(ToolType.PICKAXE, 0));
        register(new Block(SOUL_SAND, "Soul Sand", TextureAtlas.TILE_SOUL_SAND)
                .hardness(0.5f).tool(ToolType.SHOVEL));
        register(new Block(NETHER_BRICK, "Nether Brick", TextureAtlas.TILE_NETHER_BRICK)
                .hardness(2.0f).tool(ToolType.PICKAXE, 0));
        register(new Block(END_STONE, "End Stone", TextureAtlas.TILE_END_STONE)
                .hardness(3.0f).tool(ToolType.PICKAXE, 0));
        register(new Block(NETHER_PORTAL, "Nether Portal", false, false, false, true,
                TextureAtlas.TILE_NETHER_PORTAL, TextureAtlas.TILE_NETHER_PORTAL,
                TextureAtlas.TILE_NETHER_PORTAL, AIR)
                .translucent().light(11).hardness(-1f));
        register(new Block(DIAMOND_ORE, "Diamond Ore", true, true, false, false,
                TextureAtlas.TILE_DIAMOND_ORE, TextureAtlas.TILE_DIAMOND_ORE,
                TextureAtlas.TILE_DIAMOND_ORE, ITEM_DIAMOND)
                .hardness(3.0f).tool(ToolType.PICKAXE, 2));
        register(new Block(REDSTONE_ORE, "Redstone Ore", true, true, false, false,
                TextureAtlas.TILE_REDSTONE_ORE, TextureAtlas.TILE_REDSTONE_ORE,
                TextureAtlas.TILE_REDSTONE_ORE, ITEM_REDSTONE_DUST)
                .hardness(3.0f).tool(ToolType.PICKAXE, 2));
        register(new Block(WOOL, "Wool", TextureAtlas.TILE_WOOL)
                .hardness(0.8f));

        // Redstone components: targetable and breakable, but walk-through and
        // non-opaque so neighbours still draw and light passes.
        register(new Block(REDSTONE_WIRE, "Redstone Wire", false, true, false, false,
                TextureAtlas.TILE_REDSTONE_WIRE, TextureAtlas.TILE_REDSTONE_WIRE,
                TextureAtlas.TILE_REDSTONE_WIRE, ITEM_REDSTONE_DUST)
                .noCollision().hardness(0f).shape(Block.Shape.FLAT));
        register(new Block(LEVER, "Lever", false, true, false, false,
                TextureAtlas.TILE_LEVER, TextureAtlas.TILE_LEVER, TextureAtlas.TILE_LEVER)
                .noCollision().hardness(0.5f).shape(Block.Shape.LEVER));
        register(new Block(REDSTONE_TORCH, "Redstone Torch", false, true, false, false,
                TextureAtlas.TILE_REDSTONE_TORCH, TextureAtlas.TILE_REDSTONE_TORCH,
                TextureAtlas.TILE_REDSTONE_TORCH, REDSTONE_TORCH)
                .noCollision().light(7).hardness(0f).shape(Block.Shape.TORCH));
        register(new Block(REDSTONE_TORCH_OFF, "Redstone Torch", false, true, false, false,
                TextureAtlas.TILE_REDSTONE_TORCH_OFF, TextureAtlas.TILE_REDSTONE_TORCH_OFF,
                TextureAtlas.TILE_REDSTONE_TORCH_OFF, REDSTONE_TORCH)
                .noCollision().hardness(0f).shape(Block.Shape.TORCH));
        register(new Block(STONE_BUTTON, "Stone Button", false, true, false, false,
                TextureAtlas.TILE_STONE_BUTTON, TextureAtlas.TILE_STONE_BUTTON,
                TextureAtlas.TILE_STONE_BUTTON)
                .noCollision().hardness(0.5f).tool(ToolType.PICKAXE, 0).shape(Block.Shape.BUTTON));
        register(new Block(REDSTONE_LAMP, "Redstone Lamp", TextureAtlas.TILE_REDSTONE_LAMP)
                .hardness(0.3f));
        register(new Block(REDSTONE_LAMP_LIT, "Redstone Lamp", true, true, false, false,
                TextureAtlas.TILE_REDSTONE_LAMP_LIT, TextureAtlas.TILE_REDSTONE_LAMP_LIT,
                TextureAtlas.TILE_REDSTONE_LAMP_LIT, REDSTONE_LAMP)
                .light(15).hardness(0.3f));
        register(new Block(REDSTONE_BLOCK, "Block of Redstone", TextureAtlas.TILE_REDSTONE_BLOCK)
                .hardness(5.0f).tool(ToolType.PICKAXE, 0));
        // Command block: indestructible operator tool, driven by redstone power.
        register(new Block(COMMAND_BLOCK, "Command Block", TextureAtlas.TILE_COMMAND_BLOCK)
                .hardness(-1f));

        // Farming: tilled soil (full cube, dirt sides) and the wheat crop.
        register(new Block(FARMLAND, "Farmland", true, true, false, false,
                TextureAtlas.TILE_FARMLAND, TextureAtlas.TILE_DIRT, TextureAtlas.TILE_DIRT, DIRT)
                .hardness(0.6f).tool(ToolType.SHOVEL));
        // Wheat: targetable, walk-through crossed-quad crop; drops handled in
        // Game by growth stage, so dropId is just the fallback seeds.
        register(new Block(WHEAT_CROP, "Wheat", false, true, false, false,
                TextureAtlas.TILE_WHEAT_0, TextureAtlas.TILE_WHEAT_0, TextureAtlas.TILE_WHEAT_0,
                ITEM_SEEDS)
                .noCollision().hardness(0f).shape(Block.Shape.CROP));
        // Bed: two-block (head/foot via metadata) sleep block; drop handled in
        // Game so both halves break for a single bed item.
        register(new Block(BED, "Bed", false, true, false, false,
                TextureAtlas.TILE_BED_TOP, TextureAtlas.TILE_BED_SIDE, TextureAtlas.TILE_BED_SIDE, AIR)
                .hardness(0.2f).shape(Block.Shape.BED));

        // Enchanting & anvil blocks.
        register(new Block(BOOKSHELF, "Bookshelf", true, true, false, false,
                TextureAtlas.TILE_PLANKS, TextureAtlas.TILE_PLANKS, TextureAtlas.TILE_BOOKSHELF, BOOKSHELF)
                .hardness(1.5f).tool(ToolType.AXE));
        register(new Block(ENCHANTING_TABLE, "Enchanting Table", true, true, false, false,
                TextureAtlas.TILE_ENCHANT_TABLE_TOP, TextureAtlas.TILE_OBSIDIAN,
                TextureAtlas.TILE_ENCHANT_TABLE_SIDE)
                .hardness(5.0f).tool(ToolType.PICKAXE, 0));
        register(new Block(ANVIL, "Anvil", true, true, false, false,
                TextureAtlas.TILE_ANVIL_TOP, TextureAtlas.TILE_ANVIL_SIDE, TextureAtlas.TILE_ANVIL_SIDE)
                .hardness(5.0f).tool(ToolType.PICKAXE, 0));

        // Wooden door, a two-tall prop. Targetable and breakable but non-opaque
        // (light passes). The closed half collides; the open half does not. The
        // drop is handled in Game so both halves yield a single door item.
        register(new Block(WOODEN_DOOR, "Wooden Door", false, true, false, false,
                TextureAtlas.TILE_DOOR_TOP, TextureAtlas.TILE_DOOR_BOTTOM, TextureAtlas.TILE_DOOR_BOTTOM, AIR)
                .hardness(3.0f).tool(ToolType.AXE).shape(Block.Shape.DOOR));
        register(new Block(WOODEN_DOOR_OPEN, "Wooden Door", false, true, false, false,
                TextureAtlas.TILE_DOOR_TOP, TextureAtlas.TILE_DOOR_BOTTOM, TextureAtlas.TILE_DOOR_BOTTOM, AIR)
                .noCollision().hardness(3.0f).tool(ToolType.AXE).shape(Block.Shape.DOOR));

        // ---- Village blocks ----
        register(new Block(SANDSTONE, "Sandstone", true, true, false, false,
                TextureAtlas.TILE_SANDSTONE_TOP, TextureAtlas.TILE_SANDSTONE_TOP,
                TextureAtlas.TILE_SANDSTONE_SIDE)
                .hardness(0.8f).tool(ToolType.PICKAXE, 0));
        register(new Block(DIRT_PATH, "Dirt Path", true, true, false, false,
                TextureAtlas.TILE_DIRT_PATH, TextureAtlas.TILE_DIRT, TextureAtlas.TILE_DIRT, DIRT)
                .hardness(0.6f).tool(ToolType.SHOVEL));
        register(new Block(HAY_BLOCK, "Hay Bale", true, true, false, false,
                TextureAtlas.TILE_PUMPKIN_TOP, TextureAtlas.TILE_PUMPKIN_TOP, TextureAtlas.TILE_HAY_SIDE)
                .hardness(0.5f).tool(ToolType.NONE));
        // Chest: full cube, distinct front latch. Contents live in a ChestEntity
        // keyed by position in the World, like furnaces.
        register(new Block(CHEST, "Chest", true, true, false, false,
                TextureAtlas.TILE_CHEST_TOP, TextureAtlas.TILE_CHEST_TOP, TextureAtlas.TILE_CHEST_SIDE)
                .faceTile(Direction.NORTH, TextureAtlas.TILE_CHEST_FRONT)
                .hardness(2.5f).tool(ToolType.AXE));
        // Carved pumpkin: the face shows on the north side (used to build golems).
        register(new Block(PUMPKIN, "Pumpkin", true, true, false, false,
                TextureAtlas.TILE_PUMPKIN_TOP, TextureAtlas.TILE_PUMPKIN_TOP, TextureAtlas.TILE_PUMPKIN_SIDE)
                .faceTile(Direction.NORTH, TextureAtlas.TILE_PUMPKIN_FACE)
                .hardness(1.0f).tool(ToolType.AXE));
        // Torch: a bright point light on a thin post (reuses the torch prop shape).
        register(new Block(TORCH, "Torch", false, true, false, false,
                TextureAtlas.TILE_TORCH, TextureAtlas.TILE_TORCH, TextureAtlas.TILE_TORCH)
                .noCollision().light(14).hardness(0f).shape(Block.Shape.TORCH));
        // Ladder: a flat climbable face (climbing not simulated yet — decorative).
        register(new Block(LADDER, "Ladder", false, true, false, false,
                TextureAtlas.TILE_LADDER, TextureAtlas.TILE_LADDER, TextureAtlas.TILE_LADDER)
                .noCollision().hardness(0.4f).tool(ToolType.AXE).shape(Block.Shape.FLAT));
        // Fence and fence gate: rendered as full posts for now (no slim geometry).
        register(new Block(FENCE, "Fence", false, true, false, false,
                TextureAtlas.TILE_PLANKS, TextureAtlas.TILE_PLANKS, TextureAtlas.TILE_PLANKS, FENCE)
                .hardness(2.0f).tool(ToolType.AXE));
        register(new Block(FENCE_GATE, "Fence Gate", false, true, false, false,
                TextureAtlas.TILE_PLANKS, TextureAtlas.TILE_PLANKS, TextureAtlas.TILE_PLANKS, FENCE_GATE)
                .hardness(2.0f).tool(ToolType.AXE));
        register(new Block(FENCE_GATE_OPEN, "Fence Gate", false, true, false, false,
                TextureAtlas.TILE_PLANKS, TextureAtlas.TILE_PLANKS, TextureAtlas.TILE_PLANKS, FENCE_GATE)
                .noCollision().hardness(2.0f).tool(ToolType.AXE));
        // Villager workstations.
        register(new Block(COMPOSTER, "Composter", true, true, false, false,
                TextureAtlas.TILE_COMPOSTER, TextureAtlas.TILE_PLANKS, TextureAtlas.TILE_PLANKS)
                .hardness(0.6f).tool(ToolType.AXE));
        register(new Block(LECTERN, "Lectern", true, true, false, false,
                TextureAtlas.TILE_LECTERN, TextureAtlas.TILE_PLANKS, TextureAtlas.TILE_BOOKSHELF)
                .hardness(2.5f).tool(ToolType.AXE));
        register(new Block(BLAST_FURNACE, "Blast Furnace", true, true, false, false,
                TextureAtlas.TILE_FURNACE_TOP, TextureAtlas.TILE_FURNACE_TOP, TextureAtlas.TILE_FURNACE_SIDE)
                .faceTile(Direction.NORTH, TextureAtlas.TILE_BLAST_FURNACE_FRONT)
                .hardness(3.5f).tool(ToolType.PICKAXE, 0));
        register(new Block(SMOKER, "Smoker", true, true, false, false,
                TextureAtlas.TILE_LOG_TOP, TextureAtlas.TILE_LOG_TOP, TextureAtlas.TILE_LOG_SIDE)
                .faceTile(Direction.NORTH, TextureAtlas.TILE_SMOKER_FRONT)
                .hardness(3.5f).tool(ToolType.PICKAXE, 0));
        register(new Block(BREWING_STAND, "Brewing Stand", false, true, false, false,
                TextureAtlas.TILE_BREWING_STAND, TextureAtlas.TILE_BREWING_STAND,
                TextureAtlas.TILE_BREWING_STAND)
                .hardness(0.5f).tool(ToolType.PICKAXE, 0));
        // Block of Iron: crafting material and the body of a built iron golem.
        register(new Block(IRON_BLOCK, "Block of Iron", TextureAtlas.TILE_IRON_BLOCK)
                .hardness(5.0f).tool(ToolType.PICKAXE, 1));
    }

    /** True for any block driven by the redstone simulation. */
    public static boolean isRedstoneComponent(int id) {
        return id == REDSTONE_WIRE || id == LEVER || id == STONE_BUTTON
                || id == REDSTONE_TORCH || id == REDSTONE_TORCH_OFF
                || id == REDSTONE_LAMP || id == REDSTONE_LAMP_LIT || id == REDSTONE_BLOCK
                || id == COMMAND_BLOCK;
    }

    private BlockRegistry() {
    }

    private static Block register(Block block) {
        BLOCKS[block.id] = block;
        return block;
    }

    public static Block get(int id) {
        Block b = BLOCKS[id & 0xFF];
        return b == null ? AIR_BLOCK : b;
    }

    // ---- Mod registration ----------------------------------------------------

    /** Numeric ids registered by mods, so a hot reload can free them again. */
    private static final Set<Integer> MOD_IDS = new LinkedHashSet<>();

    /**
     * Lowest free block id in [1,255], skipping ids already taken by the game or
     * a previously loaded mod.
     *
     * @throws IllegalStateException when no id is free
     */
    public static synchronized int allocId() {
        for (int id = 1; id < BLOCKS.length; id++) {
            if (BLOCKS[id] == null) {
                return id;
            }
        }
        throw new IllegalStateException("No free block id (all 256 in use)");
    }

    /**
     * Installs a mod block at its (already-allocated) id.
     *
     * @throws IllegalStateException if the id is occupied by a non-mod block
     */
    public static synchronized Block registerDynamic(Block block) {
        if (BLOCKS[block.id] != null && !MOD_IDS.contains(block.id)) {
            throw new IllegalStateException("Block id " + block.id + " already in use");
        }
        BLOCKS[block.id] = block;
        MOD_IDS.add(block.id);
        return block;
    }

    /** Removes every mod block, freeing their ids (used by hot reload). */
    public static synchronized void clearDynamic() {
        for (int id : MOD_IDS) {
            BLOCKS[id] = null;
        }
        MOD_IDS.clear();
    }

    /** Ids registered by mods, in registration order. */
    public static synchronized Set<Integer> modIds() {
        return new LinkedHashSet<>(MOD_IDS);
    }
}
