package com.minecraft.texture.generated;

import com.minecraft.texture.TextureAtlas;

import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Procedural 16x16 pixel-art tiles in the spirit of early Minecraft.
 * Every painter seeds its own Random so the atlas is identical every run.
 */
public final class TileTextures {

    private static final int SIZE = TextureAtlas.TILE_SIZE;

    private TileTextures() {
    }

    public static BufferedImage buildAtlas() {
        BufferedImage atlas = new BufferedImage(
                TextureAtlas.ATLAS_SIZE, TextureAtlas.ATLAS_SIZE, BufferedImage.TYPE_INT_ARGB);
        setTile(atlas, TextureAtlas.TILE_GRASS_TOP, grassTop());
        setTile(atlas, TextureAtlas.TILE_GRASS_SIDE, grassSide());
        setTile(atlas, TextureAtlas.TILE_DIRT, dirt());
        setTile(atlas, TextureAtlas.TILE_STONE, stone());
        setTile(atlas, TextureAtlas.TILE_COBBLESTONE, cobblestone());
        setTile(atlas, TextureAtlas.TILE_BEDROCK, bedrock());
        setTile(atlas, TextureAtlas.TILE_SAND, sand());
        setTile(atlas, TextureAtlas.TILE_GRAVEL, gravel());
        setTile(atlas, TextureAtlas.TILE_LOG_SIDE, logSide());
        setTile(atlas, TextureAtlas.TILE_LOG_TOP, logTop());
        setTile(atlas, TextureAtlas.TILE_LEAVES, leaves());
        setTile(atlas, TextureAtlas.TILE_PLANKS, planks());
        setTile(atlas, TextureAtlas.TILE_WATER, water());
        setTile(atlas, TextureAtlas.TILE_GLASS, glass());
        setTile(atlas, TextureAtlas.TILE_COAL_ORE, ore(101, 45, 45, 45));
        setTile(atlas, TextureAtlas.TILE_IRON_ORE, ore(102, 216, 175, 147));
        setTile(atlas, TextureAtlas.TILE_GOLD_ORE, ore(103, 252, 238, 75));
        setTile(atlas, TextureAtlas.TILE_DIAMOND_ORE, ore(104, 93, 236, 211));
        setTile(atlas, TextureAtlas.TILE_REDSTONE_ORE, ore(105, 255, 60, 60));
        setTile(atlas, TextureAtlas.TILE_CRAFTING_TABLE_TOP, craftingTableTop());
        setTile(atlas, TextureAtlas.TILE_CRAFTING_TABLE_SIDE, craftingTableSide(false));
        setTile(atlas, TextureAtlas.TILE_CRAFTING_TABLE_FRONT, craftingTableSide(true));
        for (int stage = 0; stage < 10; stage++) {
            setTile(atlas, TextureAtlas.TILE_CRACK_0 + stage, crack(stage));
        }
        setTile(atlas, TextureAtlas.TILE_SUN, sun());
        setTile(atlas, TextureAtlas.TILE_MOON, moon());
        setTile(atlas, TextureAtlas.TILE_HEART_BG, heart(0));
        setTile(atlas, TextureAtlas.TILE_HEART_FULL, heart(2));
        setTile(atlas, TextureAtlas.TILE_HEART_HALF, heart(1));
        setTile(atlas, TextureAtlas.TILE_FURNACE_TOP, furnaceTop());
        setTile(atlas, TextureAtlas.TILE_FURNACE_SIDE, furnaceSide());
        setTile(atlas, TextureAtlas.TILE_FURNACE_FRONT, furnaceFront(false));
        setTile(atlas, TextureAtlas.TILE_FURNACE_FRONT_LIT, furnaceFront(true));
        setTile(atlas, TextureAtlas.TILE_GLOWSTONE, glowstone());
        setTile(atlas, TextureAtlas.TILE_NETHERRACK, netherrack());
        setTile(atlas, TextureAtlas.TILE_SOUL_SAND, soulSand());
        setTile(atlas, TextureAtlas.TILE_LAVA, lava());
        setTile(atlas, TextureAtlas.TILE_OBSIDIAN, obsidian());
        setTile(atlas, TextureAtlas.TILE_NETHER_BRICK, netherBrick());
        setTile(atlas, TextureAtlas.TILE_END_STONE, endStone());
        setTile(atlas, TextureAtlas.TILE_NETHER_PORTAL, netherPortal());
        setTile(atlas, TextureAtlas.TILE_FLINT_AND_STEEL, flintAndSteel());
        setTile(atlas, TextureAtlas.TILE_WOOL, wool());
        setTile(atlas, TextureAtlas.TILE_REDSTONE_WIRE, redstoneWire());
        setTile(atlas, TextureAtlas.TILE_LEVER, lever());
        setTile(atlas, TextureAtlas.TILE_REDSTONE_TORCH, redstoneTorch(true));
        setTile(atlas, TextureAtlas.TILE_REDSTONE_TORCH_OFF, redstoneTorch(false));
        setTile(atlas, TextureAtlas.TILE_STONE_BUTTON, stoneButton());
        setTile(atlas, TextureAtlas.TILE_REDSTONE_LAMP, redstoneLamp(false));
        setTile(atlas, TextureAtlas.TILE_REDSTONE_LAMP_LIT, redstoneLamp(true));
        setTile(atlas, TextureAtlas.TILE_REDSTONE_BLOCK, redstoneBlock());
        setTile(atlas, TextureAtlas.TILE_COMMAND_BLOCK, commandBlock());
        setTile(atlas, TextureAtlas.TILE_FARMLAND, farmland(false));
        setTile(atlas, TextureAtlas.TILE_FARMLAND_WET, farmland(true));
        for (int stage = 0; stage < 8; stage++) {
            setTile(atlas, TextureAtlas.TILE_WHEAT_0 + stage, wheatCrop(stage));
        }
        setTile(atlas, TextureAtlas.TILE_SEEDS, seedsItem());
        setTile(atlas, TextureAtlas.TILE_WHEAT, wheatItem());
        setTile(atlas, TextureAtlas.TILE_FOOD_BG, drumstick(0));
        setTile(atlas, TextureAtlas.TILE_FOOD_FULL, drumstick(2));
        setTile(atlas, TextureAtlas.TILE_FOOD_HALF, drumstick(1));
        setTile(atlas, TextureAtlas.TILE_BED_TOP, bedTop(false));
        setTile(atlas, TextureAtlas.TILE_BED_HEAD, bedTop(true));
        setTile(atlas, TextureAtlas.TILE_BED_SIDE, bedSide());
        setTile(atlas, TextureAtlas.TILE_BED_ITEM, bedItem());
        setTile(atlas, TextureAtlas.TILE_XP_ORB, xpOrb());
        setTile(atlas, TextureAtlas.TILE_BOOK, book(false));
        setTile(atlas, TextureAtlas.TILE_ENCHANTED_BOOK, book(true));
        setTile(atlas, TextureAtlas.TILE_LAPIS, lapisItem());
        setTile(atlas, TextureAtlas.TILE_BOOKSHELF, bookshelf());
        setTile(atlas, TextureAtlas.TILE_ENCHANT_TABLE_TOP, enchantTableTop());
        setTile(atlas, TextureAtlas.TILE_ENCHANT_TABLE_SIDE, enchantTableSide());
        setTile(atlas, TextureAtlas.TILE_ANVIL_TOP, anvilTop());
        setTile(atlas, TextureAtlas.TILE_ANVIL_SIDE, anvilSide());
        setTile(atlas, TextureAtlas.TILE_DOOR_TOP, doorPanel(true));
        setTile(atlas, TextureAtlas.TILE_DOOR_BOTTOM, doorPanel(false));
        setTile(atlas, TextureAtlas.TILE_DOOR_ITEM, doorItem());
        // Village blocks.
        setTile(atlas, TextureAtlas.TILE_SANDSTONE_TOP, sandstone(true));
        setTile(atlas, TextureAtlas.TILE_SANDSTONE_SIDE, sandstone(false));
        setTile(atlas, TextureAtlas.TILE_DIRT_PATH, dirtPath());
        setTile(atlas, TextureAtlas.TILE_CHEST_TOP, chestFace(2));
        setTile(atlas, TextureAtlas.TILE_CHEST_FRONT, chestFace(1));
        setTile(atlas, TextureAtlas.TILE_CHEST_SIDE, chestFace(0));
        setTile(atlas, TextureAtlas.TILE_TORCH, torch());
        setTile(atlas, TextureAtlas.TILE_LADDER, ladder());
        setTile(atlas, TextureAtlas.TILE_PUMPKIN_TOP, pumpkinTop());
        setTile(atlas, TextureAtlas.TILE_PUMPKIN_SIDE, pumpkinSide(false));
        setTile(atlas, TextureAtlas.TILE_PUMPKIN_FACE, pumpkinSide(true));
        setTile(atlas, TextureAtlas.TILE_COMPOSTER, composter());
        setTile(atlas, TextureAtlas.TILE_LECTERN, lectern());
        setTile(atlas, TextureAtlas.TILE_BLAST_FURNACE_FRONT, machineFront(true));
        setTile(atlas, TextureAtlas.TILE_SMOKER_FRONT, machineFront(false));
        setTile(atlas, TextureAtlas.TILE_BREWING_STAND, brewingStand());
        setTile(atlas, TextureAtlas.TILE_HAY_SIDE, haySide());
        setTile(atlas, TextureAtlas.TILE_IRON_BLOCK, ironBlock());
        ItemSprites.buildInto(atlas);
        return atlas;
    }

    /** Flat white wool with a soft fibrous noise. */
    private static int[] wool() {
        int[] px = noiseTile(420, 226, 226, 220, 8);
        Random random = new Random(421);
        for (int i = 0; i < 24; i++) {
            int x = random.nextInt(SIZE);
            int y = random.nextInt(SIZE);
            px[y * SIZE + x] = argb(255, 240, 240, 236);
        }
        return px;
    }

    /** A red dust cross on a transparent tile (full-cube wire stand-in). */
    private static int[] redstoneWire() {
        int[] px = new int[SIZE * SIZE];
        Random random = new Random(422);
        for (int i = 0; i < SIZE; i++) {
            int d = random.nextInt(40);
            // Horizontal and vertical arms, 2px wide through the centre.
            for (int t = 7; t <= 8; t++) {
                px[t * SIZE + i] = argb(255, 150 + d, 20, 20);
                px[i * SIZE + t] = argb(255, 150 + d, 20, 20);
            }
        }
        return px;
    }

    /** Lever: a stone base with a pale handle stub. */
    private static int[] lever() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 10; y < SIZE; y++) {
            for (int x = 5; x < 11; x++) {
                px[y * SIZE + x] = argb(255, 110, 110, 110);
            }
        }
        for (int y = 2; y < 11; y++) {
            px[y * SIZE + 7] = argb(255, 150, 120, 90);
            px[y * SIZE + 8] = argb(255, 168, 138, 104);
        }
        px[1 * SIZE + 7] = argb(255, 200, 200, 200);
        px[1 * SIZE + 8] = argb(255, 200, 200, 200);
        return px;
    }

    /** Redstone torch: wooden stick with a red (or dark) glowing tip. */
    private static int[] redstoneTorch(boolean lit) {
        int[] px = new int[SIZE * SIZE];
        for (int y = 6; y < SIZE; y++) {
            px[y * SIZE + 7] = argb(255, 104, 78, 48);
            px[y * SIZE + 8] = argb(255, 124, 94, 58);
        }
        int tip = lit ? argb(255, 235, 50, 40) : argb(255, 110, 28, 24);
        int glow = lit ? argb(255, 255, 120, 90) : argb(255, 140, 40, 34);
        for (int y = 3; y <= 5; y++) {
            for (int x = 6; x <= 9; x++) {
                px[y * SIZE + x] = tip;
            }
        }
        px[3 * SIZE + 7] = glow;
        px[3 * SIZE + 8] = glow;
        return px;
    }

    /** Stone button: small raised stone nub on a darker face. */
    private static int[] stoneButton() {
        int[] px = noiseTile(423, 122, 122, 122, 6);
        for (int y = 6; y < 10; y++) {
            for (int x = 5; x < 11; x++) {
                px[y * SIZE + x] = argb(255, 150, 150, 150);
            }
        }
        return px;
    }

    /** Redstone lamp: warm glowing grid when lit, dim when off. */
    private static int[] redstoneLamp(boolean lit) {
        int base = lit ? 190 : 70;
        int[] px = noiseTile(lit ? 424 : 425, base, lit ? base - 60 : 50, lit ? 60 : 44, 10);
        int line = lit ? argb(255, 120, 80, 30) : argb(255, 50, 36, 30);
        for (int i = 0; i < SIZE; i++) {
            px[5 * SIZE + i] = line;
            px[10 * SIZE + i] = line;
            px[i * SIZE + 5] = line;
            px[i * SIZE + 10] = line;
        }
        return px;
    }

    /** Solid redstone block: deep red ore-like speckle. */
    private static int[] redstoneBlock() {
        int[] px = noiseTile(426, 170, 30, 30, 14);
        Random random = new Random(427);
        for (int i = 0; i < 20; i++) {
            int x = random.nextInt(SIZE);
            int y = random.nextInt(SIZE);
            px[y * SIZE + x] = argb(255, 220, 70, 60);
        }
        return px;
    }

    /** Tan-orange block with a darker circuit weave and a central arrow. */
    private static int[] commandBlock() {
        int[] px = noiseTile(428, 196, 138, 92, 10);
        int trace = argb(255, 150, 100, 64);
        // Woven circuit traces.
        for (int i = 0; i < SIZE; i++) {
            if ((i & 3) == 0) {
                for (int j = 0; j < SIZE; j++) {
                    px[j * SIZE + i] = trace;
                    px[i * SIZE + j] = trace;
                }
            }
        }
        // Central rightward arrow (command flow).
        int head = argb(255, 96, 70, 44);
        for (int x = 4; x <= 10; x++) {
            px[8 * SIZE + x] = head;
            px[7 * SIZE + x] = head;
        }
        for (int d = 0; d <= 3; d++) {
            px[(5 + d) * SIZE + (8 + d)] = head;
            px[(10 - d) * SIZE + (8 + d)] = head;
        }
        return px;
    }

    /** Soft yellow-white square, brightest in the middle. */
    private static int[] sun() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double dx = (x - 7.5) / 7.5;
                double dy = (y - 7.5) / 7.5;
                double d = Math.max(Math.abs(dx), Math.abs(dy));
                int warm = (int) (255 - d * 70);
                px[y * SIZE + x] = argb(255, 255, warm, (int) (180 - d * 110));
            }
        }
        return px;
    }

    /** Pale gray disc-square with darker crater patches. */
    private static int[] moon() {
        int[] px = noiseTile(200, 214, 217, 222, 8);
        Random random = new Random(201);
        for (int i = 0; i < 7; i++) {
            int cx = 2 + random.nextInt(12);
            int cy = 2 + random.nextInt(12);
            int radius = 1 + random.nextInt(2);
            for (int y = -radius; y <= radius; y++) {
                for (int x = -radius; x <= radius; x++) {
                    if (x * x + y * y <= radius * radius) {
                        int ix = cx + x;
                        int iy = cy + y;
                        if (ix >= 0 && ix < SIZE && iy >= 0 && iy < SIZE) {
                            px[iy * SIZE + ix] = argb(255, 170, 174, 184);
                        }
                    }
                }
            }
        }
        return px;
    }

    /**
     * 9x9 heart in the tile's top-left corner; the rest is transparent.
     * Fill: 0 = empty container, 1 = left half red, 2 = full red.
     */
    private static int[] heart(int fill) {
        String[] shape = {
                ".XX.XX...",
                "XXXXXXX..",
                "XXXXXXX..",
                "XXXXXXX..",
                ".XXXXX...",
                "..XXX....",
                "...X.....",
                ".........",
                ".........",
        };
        int outline = argb(255, 25, 25, 25);
        int container = argb(255, 68, 68, 68);
        int red = argb(255, 211, 27, 27);
        int highlight = argb(255, 245, 110, 110);
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < 9; y++) {
            for (int x = 0; x < 9; x++) {
                if (shape[y].charAt(x) != 'X') {
                    continue;
                }
                boolean edge = y == 0 || y == 6 || x == 0 || x == 8
                        || shape[y - 1].charAt(x) != 'X' || shape[y + 1].charAt(x) != 'X'
                        || x + 1 > 8 || shape[y].charAt(x + 1) != 'X'
                        || x - 1 < 0 || shape[y].charAt(x - 1) != 'X';
                int color;
                if (edge) {
                    color = outline;
                } else if (fill == 2 || (fill == 1 && x <= 3)) {
                    color = (y == 1 && (x == 2 || x == 5)) ? highlight : red;
                } else {
                    color = container;
                }
                px[y * SIZE + x] = color;
            }
        }
        return px;
    }

    private static void setTile(BufferedImage atlas, int tile, int[] pixels) {
        int tx = (tile % TextureAtlas.TILES_PER_ROW) * SIZE;
        int ty = (tile / TextureAtlas.TILES_PER_ROW) * SIZE;
        atlas.setRGB(tx, ty, SIZE, SIZE, pixels, 0, SIZE);
    }

    private static int argb(int a, int r, int g, int b) {
        return (a << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : Math.min(v, 255);
    }

    /** Per-pixel brightness noise around a base color. */
    private static int[] noiseTile(long seed, int r, int g, int b, int spread) {
        Random random = new Random(seed);
        int[] px = new int[SIZE * SIZE];
        for (int i = 0; i < px.length; i++) {
            int d = random.nextInt(spread * 2 + 1) - spread;
            px[i] = argb(255, r + d, g + d, b + d);
        }
        return px;
    }

    private static int[] grassTop() {
        return noiseTile(1, 106, 170, 64, 18);
    }

    private static int[] dirt() {
        return noiseTile(2, 134, 96, 67, 16);
    }

    private static int[] grassSide() {
        int[] px = noiseTile(3, 134, 96, 67, 16);
        Random random = new Random(4);
        for (int x = 0; x < SIZE; x++) {
            int depth = 2 + random.nextInt(3);
            for (int y = 0; y < depth; y++) {
                int d = random.nextInt(25) - 12;
                px[y * SIZE + x] = argb(255, 106 + d, 170 + d, 64 + d);
            }
        }
        return px;
    }

    private static int[] stone() {
        int[] px = noiseTile(5, 127, 127, 127, 9);
        Random random = new Random(6);
        for (int i = 0; i < 14; i++) {
            int x = random.nextInt(SIZE);
            int y = random.nextInt(SIZE);
            px[y * SIZE + x] = argb(255, 105, 105, 105);
        }
        return px;
    }

    private static int[] cobblestone() {
        Random random = new Random(7);
        // Jittered 4x4 grid of stone centers; mortar where two are equally near.
        double[] cx = new double[16];
        double[] cy = new double[16];
        int[] shade = new int[16];
        for (int gy = 0; gy < 4; gy++) {
            for (int gx = 0; gx < 4; gx++) {
                int i = gy * 4 + gx;
                cx[i] = gx * 4 + 1 + random.nextInt(3);
                cy[i] = gy * 4 + 1 + random.nextInt(3);
                shade[i] = 115 + random.nextInt(35);
            }
        }
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double best = Double.MAX_VALUE;
                double second = Double.MAX_VALUE;
                int bestIndex = 0;
                for (int i = 0; i < 16; i++) {
                    double dx = x - cx[i];
                    double dy = y - cy[i];
                    double d = Math.sqrt(dx * dx + dy * dy);
                    if (d < best) {
                        second = best;
                        best = d;
                        bestIndex = i;
                    } else if (d < second) {
                        second = d;
                    }
                }
                int noise = random.nextInt(11) - 5;
                if (second - best < 1.0) {
                    px[y * SIZE + x] = argb(255, 72 + noise, 72 + noise, 72 + noise);
                } else {
                    int s = shade[bestIndex] + noise;
                    px[y * SIZE + x] = argb(255, s, s, s);
                }
            }
        }
        return px;
    }

    private static int[] bedrock() {
        return noiseTile(8, 85, 85, 85, 40);
    }

    private static int[] sand() {
        return noiseTile(9, 219, 207, 163, 12);
    }

    private static int[] gravel() {
        Random random = new Random(10);
        int[] tones = {argb(255, 90, 84, 80), argb(255, 126, 120, 115),
                argb(255, 150, 142, 134), argb(255, 110, 98, 92)};
        int[] px = new int[SIZE * SIZE];
        // 2x2 pebble cells.
        for (int cy = 0; cy < SIZE / 2; cy++) {
            for (int cx2 = 0; cx2 < SIZE / 2; cx2++) {
                int tone = tones[random.nextInt(tones.length)];
                for (int dy = 0; dy < 2; dy++) {
                    for (int dx = 0; dx < 2; dx++) {
                        px[(cy * 2 + dy) * SIZE + cx2 * 2 + dx] = tone;
                    }
                }
            }
        }
        return px;
    }

    private static int[] logSide() {
        Random random = new Random(11);
        int[] px = new int[SIZE * SIZE];
        for (int x = 0; x < SIZE; x++) {
            boolean ridge = x % 4 == 3;
            int base = ridge ? 78 : 102 + random.nextInt(14);
            for (int y = 0; y < SIZE; y++) {
                int d = random.nextInt(9) - 4;
                px[y * SIZE + x] = argb(255, base + d, (int) ((base + d) * 0.78), (int) ((base + d) * 0.48));
            }
        }
        return px;
    }

    private static int[] logTop() {
        Random random = new Random(12);
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double d = Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5));
                int noise = random.nextInt(9) - 4;
                int color;
                if (d >= 7) {
                    color = argb(255, 85 + noise, 67 + noise, 44 + noise);
                } else if (((int) d) % 2 == 0) {
                    color = argb(255, 170 + noise, 138 + noise, 87 + noise);
                } else {
                    color = argb(255, 130 + noise, 104 + noise, 60 + noise);
                }
                px[y * SIZE + x] = color;
            }
        }
        return px;
    }

    private static int[] leaves() {
        Random random = new Random(13);
        int[] px = new int[SIZE * SIZE];
        for (int i = 0; i < px.length; i++) {
            if (random.nextInt(100) < 22) {
                px[i] = 0;
            } else {
                int d = random.nextInt(41) - 20;
                px[i] = argb(255, 54 + d / 2, 92 + d, 31 + d / 2);
            }
        }
        return px;
    }

    private static int[] planks() {
        Random random = new Random(14);
        int[] px = new int[SIZE * SIZE];
        int[] seams = {3, 7, 11, 15};
        for (int y = 0; y < SIZE; y++) {
            boolean seam = false;
            for (int s : seams) {
                if (y == s) {
                    seam = true;
                    break;
                }
            }
            for (int x = 0; x < SIZE; x++) {
                int d = random.nextInt(13) - 6;
                if (seam) {
                    px[y * SIZE + x] = argb(255, 110 + d, 88 + d, 52 + d);
                } else {
                    px[y * SIZE + x] = argb(255, 156 + d, 127 + d, 78 + d);
                }
            }
        }
        // Vertical plank joints, offset every other row of planks.
        for (int plank = 0; plank < 4; plank++) {
            int jointX = plank % 2 == 0 ? 4 : 12;
            for (int y = plank * 4; y < plank * 4 + 3; y++) {
                px[y * SIZE + jointX] = argb(255, 104, 84, 50);
            }
        }
        return px;
    }

    private static int[] water() {
        Random random = new Random(15);
        int[] px = new int[SIZE * SIZE];
        for (int i = 0; i < px.length; i++) {
            int d = random.nextInt(21) - 10;
            px[i] = argb(178, 47 + d, 93 + d, 224 + d);
        }
        return px;
    }

    private static int[] glass() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (x == 0 || x == 15 || y == 0 || y == 15) {
                    px[y * SIZE + x] = argb(255, 210, 230, 240);
                } else if (x == y + 3 && y < 6) {
                    px[y * SIZE + x] = argb(180, 255, 255, 255);
                } else {
                    px[y * SIZE + x] = 0;
                }
            }
        }
        return px;
    }

    private static int[] craftingTableTop() {
        int[] px = planks();
        // Dark frame plus a lighter inner work surface.
        for (int i = 0; i < SIZE; i++) {
            px[i] = darken(px[i], 50);
            px[15 * SIZE + i] = darken(px[15 * SIZE + i], 50);
            px[i * SIZE] = darken(px[i * SIZE], 50);
            px[i * SIZE + 15] = darken(px[i * SIZE + 15], 50);
        }
        for (int y = 2; y <= 13; y++) {
            for (int x = 2; x <= 13; x++) {
                if (x == 2 || x == 13 || y == 2 || y == 13) {
                    px[y * SIZE + x] = argb(255, 168, 138, 88);
                }
            }
        }
        return px;
    }

    /** Workbench side: plank base, dark top band, tool-ish dark marks in front. */
    private static int[] craftingTableSide(boolean front) {
        int[] px = planks();
        for (int x = 0; x < SIZE; x++) {
            px[x] = darken(px[x], 60);
            px[SIZE + x] = darken(px[SIZE + x], 40);
        }
        if (front) {
            // Saw blade and hammer head silhouettes.
            for (int x = 3; x <= 7; x++) {
                px[6 * SIZE + x] = argb(255, 60, 48, 30);
                px[7 * SIZE + x] = argb(255, 60, 48, 30);
            }
            for (int y = 5; y <= 9; y++) {
                px[y * SIZE + 10] = argb(255, 70, 70, 75);
                px[y * SIZE + 11] = argb(255, 70, 70, 75);
            }
        } else {
            for (int y = 5; y <= 9; y++) {
                for (int x = 5; x <= 9; x++) {
                    if (x == 5 || x == 9 || y == 5 || y == 9) {
                        px[y * SIZE + x] = argb(255, 90, 70, 42);
                    }
                }
            }
        }
        return px;
    }

    private static int[] furnaceTop() {
        int[] px = noiseTile(107, 110, 110, 110, 8);
        for (int i = 0; i < SIZE; i++) {
            px[i] = darken(px[i], 30);
            px[15 * SIZE + i] = darken(px[15 * SIZE + i], 30);
            px[i * SIZE] = darken(px[i * SIZE], 30);
            px[i * SIZE + 15] = darken(px[i * SIZE + 15], 30);
        }
        return px;
    }

    /** Smooth gray stone casing with darker edges. */
    private static int[] furnaceSide() {
        int[] px = noiseTile(108, 122, 122, 122, 7);
        Random random = new Random(109);
        for (int i = 0; i < 12; i++) {
            int x = random.nextInt(SIZE);
            int y = random.nextInt(SIZE);
            px[y * SIZE + x] = argb(255, 100, 100, 100);
        }
        for (int i = 0; i < SIZE; i++) {
            px[i] = darken(px[i], 35);
            px[15 * SIZE + i] = darken(px[15 * SIZE + i], 45);
            px[i * SIZE] = darken(px[i * SIZE], 35);
            px[i * SIZE + 15] = darken(px[i * SIZE + 15], 35);
        }
        return px;
    }

    /** Furnace mouth: dark opening low in the face; lit fills it with fire. */
    private static int[] furnaceFront(boolean lit) {
        int[] px = furnaceSide();
        Random random = new Random(lit ? 111 : 110);
        for (int y = 8; y <= 13; y++) {
            for (int x = 4; x <= 11; x++) {
                if (y == 8 || x == 4 || x == 11) {
                    px[y * SIZE + x] = argb(255, 45, 45, 45);
                } else if (lit) {
                    int flicker = random.nextInt(60);
                    px[y * SIZE + x] = (y >= 12 || random.nextInt(3) == 0)
                            ? argb(255, 255, 200 + flicker / 3, 60)
                            : argb(255, 235 - flicker, 90 + flicker, 20);
                } else {
                    px[y * SIZE + x] = argb(255, 25, 25, 25);
                }
            }
        }
        return px;
    }

    /** Glowing yellow ore-rock: warm noise with bright speckles. */
    private static int[] glowstone() {
        int[] px = noiseTile(112, 196, 150, 64, 18);
        Random random = new Random(113);
        for (int i = 0; i < 22; i++) {
            int x = random.nextInt(SIZE);
            int y = random.nextInt(SIZE);
            int b = 220 + random.nextInt(35);
            px[y * SIZE + x] = argb(255, b, b - 20, 110);
        }
        return px;
    }

    /** Mottled red-brown stone with darker veins. */
    private static int[] netherrack() {
        int[] px = noiseTile(120, 124, 46, 46, 22);
        Random random = new Random(121);
        for (int i = 0; i < 26; i++) {
            int x = random.nextInt(SIZE);
            int y = random.nextInt(SIZE);
            px[y * SIZE + x] = argb(255, 80 + random.nextInt(20), 26, 26);
        }
        return px;
    }

    /** Dark brown sand with little carved faces (the "souls"). */
    private static int[] soulSand() {
        int[] px = noiseTile(122, 84, 64, 52, 12);
        Random random = new Random(123);
        for (int i = 0; i < 4; i++) {
            int cx = 2 + random.nextInt(11);
            int cy = 2 + random.nextInt(11);
            px[cy * SIZE + cx] = argb(255, 44, 32, 26);
            px[cy * SIZE + cx + 1] = argb(255, 44, 32, 26);
            px[(cy + 2) * SIZE + cx] = argb(255, 44, 32, 26);
            px[(cy + 2) * SIZE + cx + 1] = argb(255, 44, 32, 26);
        }
        return px;
    }

    /** Bright molten orange with glowing yellow blobs. */
    private static int[] lava() {
        int[] px = noiseTile(124, 214, 90, 18, 22);
        Random random = new Random(125);
        for (int i = 0; i < 10; i++) {
            int cx = 1 + random.nextInt(13);
            int cy = 1 + random.nextInt(13);
            int radius = 1 + random.nextInt(2);
            for (int y = -radius; y <= radius; y++) {
                for (int x = -radius; x <= radius; x++) {
                    if (x * x + y * y <= radius * radius) {
                        int ix = cx + x;
                        int iy = cy + y;
                        if (ix >= 0 && ix < SIZE && iy >= 0 && iy < SIZE) {
                            px[iy * SIZE + ix] = argb(255, 255, 200 + random.nextInt(40), 70);
                        }
                    }
                }
            }
        }
        return px;
    }

    /** Near-black purple glass with faint sheen. */
    private static int[] obsidian() {
        int[] px = noiseTile(126, 22, 16, 32, 6);
        Random random = new Random(127);
        for (int i = 0; i < 8; i++) {
            int x = random.nextInt(SIZE);
            int y = random.nextInt(SIZE);
            px[y * SIZE + x] = argb(255, 60, 40, 86);
        }
        return px;
    }

    /** Dark red brick courses with mortar lines. */
    private static int[] netherBrick() {
        int[] px = noiseTile(128, 44, 22, 26, 6);
        int mortar = argb(255, 26, 12, 14);
        for (int x = 0; x < SIZE; x++) {
            px[7 * SIZE + x] = mortar;
            px[15 * SIZE + x] = mortar;
        }
        for (int y = 0; y < SIZE; y++) {
            int offset = (y < 8) ? 0 : 8;
            px[y * SIZE + ((offset + 7) % SIZE)] = mortar;
            if (y == 7 || y == 15) {
                continue;
            }
        }
        return px;
    }

    /** Pale yellow-white stone, faint speckle. */
    private static int[] endStone() {
        int[] px = noiseTile(130, 222, 224, 178, 10);
        Random random = new Random(131);
        for (int i = 0; i < 10; i++) {
            int x = random.nextInt(SIZE);
            int y = random.nextInt(SIZE);
            px[y * SIZE + x] = argb(255, 198, 200, 150);
        }
        return px;
    }

    /** Translucent swirling purple for the portal interior. */
    private static int[] netherPortal() {
        Random random = new Random(132);
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double swirl = Math.sin((x + y) * 0.7) + Math.cos((x - y) * 0.5);
                int v = 140 + (int) (swirl * 30) + random.nextInt(20);
                px[y * SIZE + x] = argb(190, v, 40, v + 30);
            }
        }
        return px;
    }

    /** Diagonal steel blade with a flint nub (item sprite). */
    private static int[] flintAndSteel() {
        int[] px = new int[SIZE * SIZE];
        int steel = argb(255, 180, 180, 190);
        int flint = argb(255, 60, 60, 66);
        for (int i = 4; i < 12; i++) {
            px[i * SIZE + i] = steel;
            px[i * SIZE + i - 1] = argb(255, 130, 130, 140);
        }
        for (int y = 9; y <= 12; y++) {
            for (int x = 3; x <= 6; x++) {
                px[y * SIZE + x] = flint;
            }
        }
        return px;
    }

    private static int darken(int argb, int amount) {
        int r = ((argb >> 16) & 0xFF) - amount;
        int g = ((argb >> 8) & 0xFF) - amount;
        int b = (argb & 0xFF) - amount;
        return argb(255, r, g, b);
    }

    /**
     * Break-progress overlay, stage 0 (light scratches) to 9 (shattered).
     * Mostly transparent; cracks are random walks radiating from the center.
     */
    private static int[] crack(int stage) {
        Random random = new Random(900 + stage);
        int[] px = new int[SIZE * SIZE];
        int walks = 3 + stage;
        int length = 4 + stage * 2;
        for (int w = 0; w < walks; w++) {
            int x = 6 + random.nextInt(4);
            int y = 6 + random.nextInt(4);
            for (int i = 0; i < length; i++) {
                px[y * SIZE + x] = argb(190, 25, 21, 18);
                x = Math.max(0, Math.min(SIZE - 1, x + random.nextInt(3) - 1));
                y = Math.max(0, Math.min(SIZE - 1, y + random.nextInt(3) - 1));
            }
        }
        return px;
    }

    /**
     * 9x9 drumstick hunger icon in the tile's top-left corner.
     * Fill: 0 = empty container, 1 = left half meat, 2 = full meat.
     */
    private static int[] drumstick(int fill) {
        String[] shape = {
                ".....XX..",
                "....XXXX.",
                "....XXXX.",
                "...XXXX..",
                "..XXXX...",
                ".XXXXX...",
                "XXXXX....",
                "XXX......",
                ".X.......",
        };
        int outline = argb(255, 30, 24, 18);
        int container = argb(255, 70, 64, 58);
        int meat = argb(255, 196, 134, 88);
        int bone = argb(255, 230, 222, 200);
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < 9; y++) {
            for (int x = 0; x < 9; x++) {
                if (shape[y].charAt(x) != 'X') {
                    continue;
                }
                boolean edge = x == 0 || y == 0 || x == 8 || y == 8
                        || shape[y - 1].charAt(x) != 'X' || shape[y + 1].charAt(x) != 'X'
                        || shape[y].charAt(x - 1) != 'X' || shape[y].charAt(x + 1) != 'X';
                int color;
                if (edge) {
                    color = outline;
                } else if (y >= 6) {
                    color = bone;
                } else if (fill == 2 || (fill == 1 && x <= 4)) {
                    color = meat;
                } else {
                    color = container;
                }
                px[y * SIZE + x] = color;
            }
        }
        return px;
    }

    /** Book item: a brown (or glinting purple) cover with pale pages. */
    private static int[] book(boolean enchanted) {
        int cover = enchanted ? argb(255, 120, 60, 180) : argb(255, 150, 60, 50);
        int[] px = new int[SIZE * SIZE];
        for (int y = 3; y <= 13; y++) {
            for (int x = 3; x <= 12; x++) {
                px[y * SIZE + x] = cover;
            }
        }
        // Page block on the right edge.
        for (int y = 4; y <= 12; y++) {
            for (int x = 11; x <= 12; x++) {
                px[y * SIZE + x] = argb(255, 236, 232, 214);
            }
        }
        // Spine.
        for (int y = 3; y <= 13; y++) {
            px[y * SIZE + 4] = argb(255, 90, 40, 34);
        }
        if (enchanted) {
            px[5 * SIZE + 7] = argb(255, 240, 220, 255);
            px[9 * SIZE + 9] = argb(255, 240, 220, 255);
        }
        return px;
    }

    /** Lapis lazuli item: clustered deep-blue chips. */
    private static int[] lapisItem() {
        int[] px = new int[SIZE * SIZE];
        Random random = new Random(460);
        for (int i = 0; i < 26; i++) {
            int x = 3 + random.nextInt(10);
            int y = 3 + random.nextInt(10);
            int b = 150 + random.nextInt(80);
            px[y * SIZE + x] = argb(255, 24, 40 + random.nextInt(30), b);
        }
        return px;
    }

    /** Bookshelf side: plank frame with a row of coloured book spines. */
    private static int[] bookshelf() {
        int[] px = planks();
        Random random = new Random(461);
        int[] bands = {2, 9};
        for (int band : bands) {
            for (int x = 1; x < 15; x++) {
                int r = 80 + random.nextInt(150);
                int g = 60 + random.nextInt(120);
                int b = 60 + random.nextInt(150);
                for (int y = band; y < band + 5; y++) {
                    px[y * SIZE + x] = argb(255, r, g, b);
                }
                if (random.nextInt(3) == 0) {
                    x++; // occasional gap/thicker book
                }
            }
        }
        return px;
    }

    /** Enchanting table top: dark obsidian with a faint cyan rune ring. */
    private static int[] enchantTableTop() {
        int[] px = noiseTile(462, 28, 22, 40, 6);
        int rune = argb(255, 90, 200, 210);
        for (int i = 4; i < 12; i++) {
            px[3 * SIZE + i] = rune;
            px[12 * SIZE + i] = rune;
            px[i * SIZE + 3] = rune;
            px[i * SIZE + 12] = rune;
        }
        return px;
    }

    /** Enchanting table side: obsidian base under a red book band. */
    private static int[] enchantTableSide() {
        int[] px = noiseTile(463, 28, 22, 40, 6);
        for (int y = 0; y <= 4; y++) {
            for (int x = 0; x < SIZE; x++) {
                int n = (x + y) % 7 - 3;
                px[y * SIZE + x] = argb(255, clamp(150 + n), clamp(40 + n), clamp(40 + n));
            }
        }
        return px;
    }

    /** Anvil top: dark iron with a lighter working face. */
    private static int[] anvilTop() {
        int[] px = noiseTile(464, 70, 70, 74, 6);
        for (int y = 4; y <= 11; y++) {
            for (int x = 3; x <= 12; x++) {
                px[y * SIZE + x] = argb(255, 96, 96, 100);
            }
        }
        return px;
    }

    /** Anvil side: tapered dark-iron block silhouette. */
    private static int[] anvilSide() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            int x0;
            int x1;
            if (y < 4) {
                x0 = 1;
                x1 = 15;
            } else if (y < 7) {
                x0 = 4;
                x1 = 12;
            } else if (y < 11) {
                x0 = 5;
                x1 = 11;
            } else {
                x0 = 2;
                x1 = 14;
            }
            for (int x = x0; x < x1; x++) {
                int n = (x * 3 + y) % 9 - 4;
                px[y * SIZE + x] = argb(255, clamp(70 + n), clamp(70 + n), clamp(74 + n));
            }
        }
        return px;
    }

    /** Small green-and-yellow experience orb on a transparent tile. */
    private static int[] xpOrb() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double dx = (x - 7.5) / 5.0;
                double dy = (y - 7.5) / 5.0;
                double d = dx * dx + dy * dy;
                if (d <= 1.0) {
                    boolean hi = d < 0.35;
                    px[y * SIZE + x] = hi ? argb(255, 224, 250, 120)
                            : argb(255, 130, 200, 40);
                }
            }
        }
        return px;
    }

    /** Bed top: red blanket; the head end adds a white pillow band. */
    private static int[] bedTop(boolean head) {
        int[] px = noiseTile(450, 176, 32, 36, 10);
        // Wooden frame edge.
        int frame = argb(255, 120, 80, 46);
        for (int i = 0; i < SIZE; i++) {
            px[i] = frame;
            px[15 * SIZE + i] = frame;
            px[i * SIZE] = frame;
            px[i * SIZE + 15] = frame;
        }
        if (head) {
            for (int y = 2; y <= 6; y++) {
                for (int x = 2; x <= 13; x++) {
                    int n = (x + y) % 3;
                    px[y * SIZE + x] = argb(255, 232 - n * 6, 232 - n * 6, 226 - n * 6);
                }
            }
        }
        return px;
    }

    /** Bed side: lower wood frame, upper red mattress stripe. */
    private static int[] bedSide() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (y >= 7) {
                    int n = (x * 7 + y) % 11 - 5;
                    px[y * SIZE + x] = argb(255, clamp(118 + n), clamp(78 + n), clamp(44 + n));
                } else {
                    int n = (x + y) % 9 - 4;
                    px[y * SIZE + x] = argb(255, clamp(176 + n), clamp(32 + n), clamp(36 + n));
                }
            }
        }
        return px;
    }

    /** Bed item sprite: a little side-on bed with pillow. */
    private static int[] bedItem() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 7; y <= 11; y++) {
            for (int x = 2; x <= 13; x++) {
                px[y * SIZE + x] = (y >= 10) ? argb(255, 120, 80, 46) : argb(255, 176, 32, 36);
            }
        }
        // Pillow at the left end.
        for (int y = 6; y <= 8; y++) {
            for (int x = 2; x <= 4; x++) {
                px[y * SIZE + x] = argb(255, 232, 232, 226);
            }
        }
        return px;
    }

    /** Tilled soil: dirt base, darker when hydrated, with two furrow lines. */
    private static int[] farmland(boolean wet) {
        int base = wet ? 70 : 110;
        int[] px = noiseTile(wet ? 430 : 431, base, wet ? base - 26 : base - 30,
                wet ? base - 38 : base - 50, 10);
        int furrow = wet ? argb(255, 52, 36, 28) : argb(255, 78, 56, 40);
        for (int x = 0; x < SIZE; x++) {
            px[5 * SIZE + x] = furrow;
            px[10 * SIZE + x] = furrow;
        }
        return px;
    }

    /**
     * Crossed-quad wheat at growth stage 0-7: short sparse green sprouts that
     * rise and turn golden as the stage increases.
     */
    private static int[] wheatCrop(int stage) {
        int[] px = new int[SIZE * SIZE];
        Random random = new Random(440 + stage);
        float t = stage / 7f;
        int top = 16 - (int) (2 + t * 12);   // taller as it grows
        int green = 96 + (int) (t * 30);
        int redC = (int) (60 + t * 150);
        int grnC = (int) (green + t * 40);
        int bluC = (int) (40 + (1 - t) * 30);
        // A few vertical stalks across the tile.
        int[] cols = {2, 5, 8, 11, 14};
        for (int col : cols) {
            for (int y = top; y < SIZE; y++) {
                int d = random.nextInt(20) - 10;
                px[y * SIZE + col] = argb(255, clamp(redC + d), clamp(grnC + d), clamp(bluC));
                if (stage >= 5 && y <= top + 3) {
                    // Grain head: brighter gold flecks near the tip.
                    px[y * SIZE + col] = argb(255, clamp(220 + d), clamp(190 + d), 70);
                }
            }
        }
        return px;
    }

    /** Loose pile of pale seeds (item sprite). */
    private static int[] seedsItem() {
        int[] px = new int[SIZE * SIZE];
        Random random = new Random(442);
        for (int i = 0; i < 18; i++) {
            int x = 4 + random.nextInt(8);
            int y = 4 + random.nextInt(8);
            int g = 150 + random.nextInt(60);
            px[y * SIZE + x] = argb(255, 120 + random.nextInt(40), g, 70);
        }
        return px;
    }

    /** Bundled golden wheat stalks (item sprite). */
    private static int[] wheatItem() {
        int[] px = new int[SIZE * SIZE];
        Random random = new Random(443);
        for (int col = 5; col <= 10; col += 2) {
            for (int y = 2; y <= 13; y++) {
                int d = random.nextInt(24) - 12;
                px[y * SIZE + col] = argb(255, clamp(214 + d), clamp(178 + d), 60);
                if (y <= 6 && (random.nextInt(2) == 0)) {
                    px[y * SIZE + col + (random.nextInt(2) == 0 ? -1 : 1)] =
                            argb(255, 235, 200, 90);
                }
            }
        }
        return px;
    }

    /**
     * Wooden door panel: vertical plank face with a dark frame. The upper
     * panel carries a small 2x2-pane window near the top; the lower panel an
     * iron handle near the right edge.
     */
    private static int[] doorPanel(boolean upper) {
        int[] px = new int[SIZE * SIZE];
        Random random = new Random(upper ? 470 : 471);
        int frame = argb(255, 96, 66, 36);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int d = random.nextInt(13) - 6;
                int base = (x == 0 || x == 15) ? 0 : argb(255, 150 + d, 120 + d, 72 + d);
                px[y * SIZE + x] = (x == 0 || x == 15) ? frame : base;
            }
        }
        // Vertical seam splitting the two plank boards.
        for (int y = 0; y < SIZE; y++) {
            px[y * SIZE + 8] = argb(255, 110, 84, 50);
        }
        // Horizontal cross-rails (top and bottom of each panel).
        for (int x = 1; x < 15; x++) {
            px[1 * SIZE + x] = frame;
            px[14 * SIZE + x] = frame;
        }
        if (upper) {
            // 2x2-pane window with a pale glass fill.
            for (int y = 4; y <= 9; y++) {
                for (int x = 4; x <= 11; x++) {
                    boolean bar = x == 4 || x == 11 || y == 4 || y == 9
                            || x == 7 || x == 8 || y == 6 || y == 7;
                    px[y * SIZE + x] = bar ? frame : argb(255, 198, 220, 230);
                }
            }
        } else {
            // Iron door handle near the right board, mid-height.
            int knob = argb(255, 210, 210, 216);
            px[8 * SIZE + 11] = knob;
            px[9 * SIZE + 11] = knob;
            px[8 * SIZE + 12] = knob;
            px[9 * SIZE + 12] = argb(255, 150, 150, 156);
        }
        return px;
    }

    /** Door item sprite: a tall thin door silhouette with a handle. */
    private static int[] doorItem() {
        int[] px = new int[SIZE * SIZE];
        int wood = argb(255, 150, 120, 72);
        int frame = argb(255, 96, 66, 36);
        for (int y = 1; y <= 14; y++) {
            for (int x = 5; x <= 11; x++) {
                boolean edge = x == 5 || x == 11 || y == 1 || y == 14;
                px[y * SIZE + x] = edge ? frame : wood;
            }
        }
        // Window panes up top.
        for (int y = 3; y <= 5; y++) {
            for (int x = 7; x <= 9; x++) {
                px[y * SIZE + x] = argb(255, 198, 220, 230);
            }
        }
        // Handle.
        px[8 * SIZE + 9] = argb(255, 210, 210, 216);
        px[9 * SIZE + 9] = argb(255, 210, 210, 216);
        return px;
    }

    /** Pale tan sandstone; the top adds a faint banded grain. */
    private static int[] sandstone(boolean top) {
        int[] px = noiseTile(top ? 480 : 481, 222, 206, 158, 7);
        int line = argb(255, 196, 178, 132);
        if (top) {
            for (int i = 0; i < SIZE; i++) {
                px[2 * SIZE + i] = line;
                px[8 * SIZE + i] = line;
                px[13 * SIZE + i] = line;
            }
        } else {
            // Capstone band at the top and a base band, like cut sandstone.
            for (int x = 0; x < SIZE; x++) {
                px[1 * SIZE + x] = line;
                px[14 * SIZE + x] = darken(px[14 * SIZE + x], 24);
            }
        }
        return px;
    }

    /** Trodden dirt path: dirt base with a worn, slightly lowered grass rim. */
    private static int[] dirtPath() {
        int[] px = noiseTile(482, 120, 92, 58, 12);
        int rim = argb(255, 96, 132, 58);
        for (int i = 0; i < SIZE; i++) {
            px[i] = rim;
            px[i * SIZE] = rim;
            px[15 * SIZE + i] = darken(px[15 * SIZE + i], 18);
        }
        return px;
    }

    /** Chest faces: 0 = side, 1 = front (with latch), 2 = top (lid seam). */
    private static int[] chestFace(int kind) {
        int[] px = noiseTile(483 + kind, 150, 110, 56, 8);
        int dark = argb(255, 96, 66, 30);
        // Plank frame edges on every face.
        for (int i = 0; i < SIZE; i++) {
            px[i] = dark;
            px[15 * SIZE + i] = dark;
            px[i * SIZE] = dark;
            px[i * SIZE + 15] = dark;
        }
        if (kind == 2) {
            for (int x = 0; x < SIZE; x++) {
                px[4 * SIZE + x] = dark; // lid seam
            }
        } else {
            // Horizontal lid line, and a latch on the front.
            for (int x = 1; x < 15; x++) {
                px[5 * SIZE + x] = dark;
            }
            if (kind == 1) {
                for (int y = 5; y <= 8; y++) {
                    for (int x = 7; x <= 9; x++) {
                        px[y * SIZE + x] = argb(255, 70, 70, 76);
                    }
                }
            }
        }
        return px;
    }

    /** Torch: wooden stick with a bright flame tip on a transparent tile. */
    private static int[] torch() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 6; y < SIZE; y++) {
            px[y * SIZE + 7] = argb(255, 132, 100, 54);
            px[y * SIZE + 8] = argb(255, 150, 116, 64);
        }
        for (int y = 2; y <= 5; y++) {
            for (int x = 6; x <= 9; x++) {
                px[y * SIZE + x] = argb(255, 255, 210, 80);
            }
        }
        px[2 * SIZE + 7] = argb(255, 255, 248, 180);
        px[2 * SIZE + 8] = argb(255, 255, 248, 180);
        return px;
    }

    /** Ladder: two vertical rails and evenly spaced rungs, transparent gaps. */
    private static int[] ladder() {
        int[] px = new int[SIZE * SIZE];
        int wood = argb(255, 150, 116, 64);
        for (int y = 0; y < SIZE; y++) {
            px[y * SIZE + 3] = wood;
            px[y * SIZE + 12] = wood;
        }
        for (int rung = 1; rung < SIZE; rung += 4) {
            for (int x = 3; x <= 12; x++) {
                px[rung * SIZE + x] = wood;
            }
        }
        return px;
    }

    /** Pumpkin top: orange rind with a stubby brown stem in the centre. */
    private static int[] pumpkinTop() {
        int[] px = noiseTile(486, 214, 134, 38, 10);
        for (int y = 6; y <= 9; y++) {
            for (int x = 6; x <= 9; x++) {
                px[y * SIZE + x] = argb(255, 120, 96, 40);
            }
        }
        return px;
    }

    /** Pumpkin side: orange rind with vertical ribs; carved face adds eyes/mouth. */
    private static int[] pumpkinSide(boolean carved) {
        int[] px = noiseTile(carved ? 487 : 488, 214, 134, 38, 10);
        int rib = argb(255, 176, 104, 28);
        for (int x = 3; x < SIZE; x += 4) {
            for (int y = 1; y < 15; y++) {
                px[y * SIZE + x] = rib;
            }
        }
        if (carved) {
            int glow = argb(255, 255, 222, 120);
            // Two triangular eyes and a grin.
            for (int i = 0; i < 3; i++) {
                px[5 * SIZE + (4 + i)] = glow;
                px[5 * SIZE + (11 - i)] = glow;
            }
            px[6 * SIZE + 5] = glow;
            px[6 * SIZE + 10] = glow;
            for (int x = 4; x <= 11; x++) {
                px[10 * SIZE + x] = glow;
            }
            px[9 * SIZE + 5] = glow;
            px[9 * SIZE + 10] = glow;
            px[11 * SIZE + 7] = glow;
            px[11 * SIZE + 8] = glow;
        }
        return px;
    }

    /** Composter: wooden slatted bin with a dark composting interior on top. */
    private static int[] composter() {
        int[] px = planks();
        int dark = argb(255, 70, 54, 30);
        for (int i = 0; i < SIZE; i++) {
            px[i] = dark;
            px[i * SIZE] = dark;
            px[i * SIZE + 15] = dark;
            px[15 * SIZE + i] = dark;
        }
        for (int y = 3; y <= 12; y++) {
            for (int x = 3; x <= 12; x++) {
                px[y * SIZE + x] = argb(255, 64, 84, 38);
            }
        }
        return px;
    }

    /** Lectern: angled wooden stand with an open book on top. */
    private static int[] lectern() {
        int[] px = planks();
        // Slanted reading surface.
        for (int y = 2; y <= 9; y++) {
            for (int x = 3; x <= 12; x++) {
                px[y * SIZE + x] = darken(px[y * SIZE + x], 20);
            }
        }
        int page = argb(255, 234, 228, 208);
        for (int y = 4; y <= 7; y++) {
            for (int x = 5; x <= 10; x++) {
                px[y * SIZE + x] = page;
            }
        }
        px[5 * SIZE + 8] = argb(255, 120, 96, 60);
        px[6 * SIZE + 8] = argb(255, 120, 96, 60);
        return px;
    }

    /** Blast furnace / smoker front: stone (or wood) casing with a hot maw. */
    private static int[] machineFront(boolean blast) {
        int[] px = blast ? noiseTile(490, 96, 96, 102, 7) : logSide();
        for (int i = 0; i < SIZE; i++) {
            px[i] = darken(px[i], 30);
            px[15 * SIZE + i] = darken(px[15 * SIZE + i], 30);
        }
        for (int y = 8; y <= 13; y++) {
            for (int x = 4; x <= 11; x++) {
                boolean edge = y == 8 || x == 4 || x == 11;
                px[y * SIZE + x] = edge ? argb(255, 40, 40, 40)
                        : argb(255, 60, 60, 64);
            }
        }
        // Glowing slits hint at the fire within.
        for (int x = 5; x <= 10; x++) {
            px[12 * SIZE + x] = argb(255, 240, 150, 50);
        }
        return px;
    }

    /** Brewing stand: dark stone base with a pale rod and three bottle necks. */
    private static int[] brewingStand() {
        int[] px = noiseTile(491, 92, 88, 84, 6);
        int rod = argb(255, 210, 210, 216);
        for (int y = 2; y <= 12; y++) {
            px[y * SIZE + 8] = rod;
        }
        int glass = argb(255, 150, 110, 60);
        int[] necks = {3, 8, 12};
        for (int nx : necks) {
            for (int y = 8; y <= 11; y++) {
                px[y * SIZE + nx] = glass;
            }
        }
        return px;
    }

    /** Block of iron: polished silver plate with a beveled border. */
    private static int[] ironBlock() {
        int[] px = noiseTile(493, 214, 214, 220, 6);
        int edge = argb(255, 170, 170, 176);
        for (int i = 0; i < SIZE; i++) {
            px[i] = edge;
            px[15 * SIZE + i] = edge;
            px[i * SIZE] = edge;
            px[i * SIZE + 15] = edge;
        }
        for (int i = 2; i < SIZE - 2; i++) {
            px[2 * SIZE + i] = argb(255, 235, 235, 240);
            px[i * SIZE + 2] = argb(255, 235, 235, 240);
        }
        return px;
    }

    /** Hay bale side: bound straw with rope edges (decorative farm block). */
    private static int[] haySide() {
        int[] px = noiseTile(492, 196, 162, 52, 12);
        int band = argb(255, 150, 120, 36);
        for (int y = 0; y < SIZE; y++) {
            px[y * SIZE] = band;
            px[y * SIZE + 15] = band;
        }
        return px;
    }

    private static int[] ore(long seed, int r, int g, int b) {
        int[] px = noiseTile(seed, 127, 127, 127, 9);
        Random random = new Random(seed * 31);
        for (int i = 0; i < 5; i++) {
            int x = random.nextInt(SIZE - 1);
            int y = random.nextInt(SIZE - 1);
            for (int dy = 0; dy < 2; dy++) {
                for (int dx = 0; dx < 2; dx++) {
                    int d = random.nextInt(21) - 10;
                    px[(y + dy) * SIZE + x + dx] = argb(255, r + d, g + d, b + d);
                }
            }
        }
        return px;
    }
}
