package com.minecraft.texture;

import com.minecraft.texture.generated.TileTextures;
import org.lwjgl.system.MemoryUtil;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.lwjgl.opengl.GL11.GL_NEAREST;
import static org.lwjgl.opengl.GL11.GL_REPEAT;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_RGBA8;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_S;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_T;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glBindTexture;
import static org.lwjgl.opengl.GL11.glDeleteTextures;
import static org.lwjgl.opengl.GL11.glGenTextures;
import static org.lwjgl.opengl.GL11.glTexImage2D;
import static org.lwjgl.opengl.GL11.glTexParameteri;
import static org.lwjgl.opengl.GL11.glTexSubImage2D;

/**
 * All block tiles packed into one 256x256 GL texture, 16x16 pixels per tile,
 * 16 tiles per row. Tile pixels are generated procedurally — no asset files.
 */
public class TextureAtlas {

    public static final int TILE_SIZE = 16;
    public static final int TILES_PER_ROW = 16;
    public static final int ATLAS_SIZE = TILE_SIZE * TILES_PER_ROW;

    public static final int TILE_GRASS_TOP = 0;
    public static final int TILE_GRASS_SIDE = 1;
    public static final int TILE_DIRT = 2;
    public static final int TILE_STONE = 3;
    public static final int TILE_COBBLESTONE = 4;
    public static final int TILE_BEDROCK = 5;
    public static final int TILE_SAND = 6;
    public static final int TILE_GRAVEL = 7;
    public static final int TILE_LOG_SIDE = 8;
    public static final int TILE_LOG_TOP = 9;
    public static final int TILE_LEAVES = 10;
    public static final int TILE_PLANKS = 11;
    public static final int TILE_WATER = 12;
    public static final int TILE_GLASS = 13;
    public static final int TILE_COAL_ORE = 14;
    public static final int TILE_IRON_ORE = 15;
    public static final int TILE_GOLD_ORE = 16;
    public static final int TILE_DIAMOND_ORE = 17;
    public static final int TILE_REDSTONE_ORE = 18;
    public static final int TILE_CRAFTING_TABLE_TOP = 19;
    public static final int TILE_CRAFTING_TABLE_SIDE = 20;
    public static final int TILE_CRAFTING_TABLE_FRONT = 21;
    /** First of 10 break-progress overlays (stages 0-9). */
    public static final int TILE_CRACK_0 = 22;
    public static final int TILE_STICK = 32;
    public static final int TILE_COAL = 33;
    public static final int TILE_DIAMOND = 34;
    public static final int TILE_IRON_INGOT = 35;
    public static final int TILE_GOLD_INGOT = 36;
    public static final int TILE_REDSTONE_DUST = 37;
    /**
     * Tool sprites: five per tier (pickaxe, axe, shovel, sword, hoe) in tier
     * order wood, stone, iron, diamond, gold — 25 tiles.
     */
    public static final int TILE_TOOLS_BASE = 38;
    public static final int TILE_SUN = 63;
    public static final int TILE_MOON = 64;
    /** Hearts are 9x9 art in the tile's top-left corner; use uvSub. */
    public static final int TILE_HEART_BG = 65;
    public static final int TILE_HEART_FULL = 66;
    public static final int TILE_HEART_HALF = 67;
    public static final int TILE_FURNACE_FRONT = 68;
    public static final int TILE_FURNACE_FRONT_LIT = 69;
    public static final int TILE_FURNACE_SIDE = 70;
    public static final int TILE_FURNACE_TOP = 71;
    public static final int TILE_GLOWSTONE = 72;
    public static final int TILE_NETHERRACK = 73;
    public static final int TILE_SOUL_SAND = 74;
    public static final int TILE_LAVA = 75;
    public static final int TILE_OBSIDIAN = 76;
    public static final int TILE_NETHER_BRICK = 77;
    public static final int TILE_END_STONE = 78;
    public static final int TILE_NETHER_PORTAL = 79;
    public static final int TILE_FLINT_AND_STEEL = 80;
    public static final int TILE_WOOL = 81;
    public static final int TILE_REDSTONE_WIRE = 82;
    public static final int TILE_LEVER = 83;
    public static final int TILE_REDSTONE_TORCH = 84;
    public static final int TILE_REDSTONE_TORCH_OFF = 85;
    public static final int TILE_STONE_BUTTON = 86;
    public static final int TILE_REDSTONE_LAMP = 87;
    public static final int TILE_REDSTONE_LAMP_LIT = 88;
    public static final int TILE_REDSTONE_BLOCK = 89;
    public static final int TILE_COMMAND_BLOCK = 90;
    // Mob-drop item sprites.
    public static final int TILE_RAW_PORKCHOP = 91;
    public static final int TILE_RAW_BEEF = 92;
    public static final int TILE_RAW_CHICKEN = 93;
    public static final int TILE_RAW_MUTTON = 94;
    public static final int TILE_LEATHER = 95;
    public static final int TILE_FEATHER = 96;
    public static final int TILE_EGG = 97;
    public static final int TILE_ROTTEN_FLESH = 98;
    // Farming.
    public static final int TILE_FARMLAND = 99;
    public static final int TILE_FARMLAND_WET = 100;
    /** First of eight wheat crop growth stages (0 = seedling, 7 = mature). */
    public static final int TILE_WHEAT_0 = 101;
    public static final int TILE_SEEDS = 109;
    public static final int TILE_WHEAT = 110;
    // Food.
    public static final int TILE_BREAD = 111;
    public static final int TILE_COOKED_BEEF = 112;
    public static final int TILE_COOKED_PORKCHOP = 113;
    public static final int TILE_COOKED_CHICKEN = 114;
    public static final int TILE_COOKED_MUTTON = 115;
    public static final int TILE_RAW_COD = 116;
    public static final int TILE_COOKED_COD = 117;
    public static final int TILE_RAW_SALMON = 118;
    public static final int TILE_COOKED_SALMON = 119;
    /** Hunger drumstick icons (9x9 art top-left; use uvSub). */
    public static final int TILE_FOOD_BG = 120;
    public static final int TILE_FOOD_FULL = 121;
    public static final int TILE_FOOD_HALF = 122;
    // Beds.
    public static final int TILE_BED_TOP = 123;
    public static final int TILE_BED_HEAD = 124;
    public static final int TILE_BED_SIDE = 125;
    public static final int TILE_BED_ITEM = 126;
    public static final int TILE_XP_ORB = 127;
    // Enchanting & anvil.
    public static final int TILE_BOOK = 128;
    public static final int TILE_ENCHANTED_BOOK = 129;
    public static final int TILE_LAPIS = 130;
    public static final int TILE_BOOKSHELF = 131;
    public static final int TILE_ENCHANT_TABLE_TOP = 132;
    public static final int TILE_ENCHANT_TABLE_SIDE = 133;
    public static final int TILE_ANVIL_TOP = 134;
    public static final int TILE_ANVIL_SIDE = 135;
    // Wooden door: upper panel (with window slot), lower panel (with handle),
    // and the flat item sprite.
    public static final int TILE_DOOR_TOP = 136;
    public static final int TILE_DOOR_BOTTOM = 137;
    public static final int TILE_DOOR_ITEM = 138;
    // Village blocks.
    public static final int TILE_SANDSTONE_TOP = 139;
    public static final int TILE_SANDSTONE_SIDE = 140;
    public static final int TILE_DIRT_PATH = 141;
    public static final int TILE_CHEST_TOP = 142;
    public static final int TILE_CHEST_FRONT = 143;
    public static final int TILE_CHEST_SIDE = 144;
    public static final int TILE_TORCH = 145;
    public static final int TILE_LADDER = 146;
    public static final int TILE_PUMPKIN_TOP = 147;
    public static final int TILE_PUMPKIN_SIDE = 148;
    public static final int TILE_PUMPKIN_FACE = 149;
    public static final int TILE_COMPOSTER = 150;
    public static final int TILE_LECTERN = 151;
    public static final int TILE_BLAST_FURNACE_FRONT = 152;
    public static final int TILE_SMOKER_FRONT = 153;
    public static final int TILE_BREWING_STAND = 154;
    public static final int TILE_HAY_SIDE = 155;
    // Village & trade item sprites.
    public static final int TILE_EMERALD = 156;
    public static final int TILE_PAPER = 157;
    public static final int TILE_POTATO = 158;
    public static final int TILE_CARROT = 159;
    public static final int TILE_APPLE = 160;
    public static final int TILE_COOKIE = 161;
    public static final int TILE_NAME_TAG = 162;
    public static final int TILE_FLINT = 163;
    public static final int TILE_ENDER_PEARL = 164;
    public static final int TILE_SADDLE = 165;
    public static final int TILE_OAK_SAPLING = 166;
    public static final int TILE_IRON_HELMET = 167;
    public static final int TILE_IRON_CHESTPLATE = 168;
    public static final int TILE_IRON_BOOTS = 169;
    public static final int TILE_DIAMOND_CHESTPLATE = 170;
    public static final int TILE_OMINOUS_BANNER = 171;
    public static final int TILE_GOLDEN_APPLE = 172;
    public static final int TILE_POTION = 173;
    public static final int TILE_IRON_BLOCK = 174;
    /**
     * Armor sprites: 4 pieces (helmet, chestplate, leggings, boots) per
     * {@link com.minecraft.item.ArmorMaterial}, laid out
     * {@code base + material.ordinal()*4 + type.ordinal()} — 36 tiles total
     * (175-210). The legacy tiles 167-170 are now unused.
     */
    public static final int TILE_ARMOR_BASE = 175;

    /**
     * First atlas slot handed out to mods. Tiles 0-210 are the game's own art;
     * 211-255 (45 slots) are free for modded block/item textures.
     */
    public static final int MOD_TILE_BASE = 211;

    /** Pixels for mod-allocated tiles, slot -> 16x16 ARGB (row-major). */
    private static final Map<Integer, int[]> DYNAMIC_TILES = new LinkedHashMap<>();
    private static int nextModTile = MOD_TILE_BASE;
    /** The single live atlas instance, so tiles added after init can be uploaded. */
    private static TextureAtlas instance;

    private int glTexture;

    /**
     * Reserves the next free atlas tile for a mod texture.
     *
     * @throws IllegalStateException when all 45 mod tiles are taken
     */
    public static synchronized int allocTile() {
        if (nextModTile >= TILES_PER_ROW * TILES_PER_ROW) {
            throw new IllegalStateException("Atlas full: no free tile (max "
                    + (TILES_PER_ROW * TILES_PER_ROW - MOD_TILE_BASE) + " mod tiles)");
        }
        return nextModTile++;
    }

    /**
     * Stores the 16x16 ARGB pixels for a tile (typically one just returned by
     * {@link #allocTile}). If the atlas is already live on the GL thread, the
     * tile is uploaded immediately; otherwise {@link #init} blits it.
     */
    public static synchronized void setTile(int slot, int[] argb) {
        DYNAMIC_TILES.put(slot, argb.clone());
        if (instance != null) {
            instance.uploadTile(slot, argb);
        }
    }

    /** Removes all mod tiles and resets the allocator (used by hot reload). */
    public static synchronized void clearDynamic() {
        DYNAMIC_TILES.clear();
        nextModTile = MOD_TILE_BASE;
    }

    public void init() {
        BufferedImage image = TileTextures.buildAtlas();
        int[] argb = image.getRGB(0, 0, ATLAS_SIZE, ATLAS_SIZE, null, 0, ATLAS_SIZE);
        // Overlay any mod tiles registered before GL came up.
        synchronized (TextureAtlas.class) {
            for (Map.Entry<Integer, int[]> e : DYNAMIC_TILES.entrySet()) {
                blitTile(argb, e.getKey(), e.getValue());
            }
            instance = this;
        }
        ByteBuffer buffer = MemoryUtil.memAlloc(ATLAS_SIZE * ATLAS_SIZE * 4);
        for (int pixel : argb) {
            buffer.put((byte) ((pixel >> 16) & 0xFF));
            buffer.put((byte) ((pixel >> 8) & 0xFF));
            buffer.put((byte) (pixel & 0xFF));
            buffer.put((byte) ((pixel >> 24) & 0xFF));
        }
        buffer.flip();

        glTexture = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, glTexture);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, ATLAS_SIZE, ATLAS_SIZE, 0, GL_RGBA, GL_UNSIGNED_BYTE, buffer);
        MemoryUtil.memFree(buffer);
    }

    public void bind() {
        glBindTexture(GL_TEXTURE_2D, glTexture);
    }

    public void dispose() {
        glDeleteTextures(glTexture);
        if (instance == this) {
            instance = null;
        }
    }

    /** Overlays one 16x16 ARGB tile into a row-major atlas pixel array. */
    private static void blitTile(int[] atlasArgb, int slot, int[] tileArgb) {
        int ox = (slot % TILES_PER_ROW) * TILE_SIZE;
        int oy = (slot / TILES_PER_ROW) * TILE_SIZE;
        for (int py = 0; py < TILE_SIZE; py++) {
            for (int px = 0; px < TILE_SIZE; px++) {
                atlasArgb[(oy + py) * ATLAS_SIZE + (ox + px)] = tileArgb[py * TILE_SIZE + px];
            }
        }
    }

    /**
     * Uploads one tile's pixels into the live GL texture via glTexSubImage2D.
     * Must run on the GL thread.
     */
    public void uploadTile(int slot, int[] tileArgb) {
        ByteBuffer buf = MemoryUtil.memAlloc(TILE_SIZE * TILE_SIZE * 4);
        for (int pixel : tileArgb) {
            buf.put((byte) ((pixel >> 16) & 0xFF));
            buf.put((byte) ((pixel >> 8) & 0xFF));
            buf.put((byte) (pixel & 0xFF));
            buf.put((byte) ((pixel >> 24) & 0xFF));
        }
        buf.flip();
        int ox = (slot % TILES_PER_ROW) * TILE_SIZE;
        int oy = (slot / TILES_PER_ROW) * TILE_SIZE;
        glBindTexture(GL_TEXTURE_2D, glTexture);
        glTexSubImage2D(GL_TEXTURE_2D, 0, ox, oy, TILE_SIZE, TILE_SIZE, GL_RGBA, GL_UNSIGNED_BYTE, buf);
        MemoryUtil.memFree(buf);
    }

    /** Atlas tile index for an armor piece of the given tier and slot. */
    public static int tileForArmor(com.minecraft.item.ArmorMaterial material,
                                   com.minecraft.item.ArmorType type) {
        return TILE_ARMOR_BASE + material.ordinal() * 4 + type.ordinal();
    }

    /**
     * Texture coordinates of a tile: {u0, v0, u1, v1}. v0 is the visual top
     * of the tile (image row order is preserved on upload).
     */
    public static float[] uv(int tile) {
        float tileUv = 1f / TILES_PER_ROW;
        float u0 = (tile % TILES_PER_ROW) * tileUv;
        float v0 = (tile / TILES_PER_ROW) * tileUv;
        return new float[]{u0, v0, u0 + tileUv, v0 + tileUv};
    }

    /** UV rect of a pixel region inside one tile (px, py, pw, ph in pixels). */
    public static float[] uvSub(int tile, int px, int py, int pw, int ph) {
        float u0 = ((tile % TILES_PER_ROW) * TILE_SIZE + px) / (float) ATLAS_SIZE;
        float v0 = ((tile / TILES_PER_ROW) * TILE_SIZE + py) / (float) ATLAS_SIZE;
        return new float[]{u0, v0, u0 + pw / (float) ATLAS_SIZE, v0 + ph / (float) ATLAS_SIZE};
    }
}
