package com.minecraft.texture.generated;

import com.minecraft.item.ArmorMaterial;
import com.minecraft.item.ArmorType;
import com.minecraft.texture.TextureAtlas;

import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Flat item sprites: tools (one 16x16 mask per tool type, recolored per
 * material tier) and raw materials. Mask characters: '.' transparent,
 * 'H' stick handle, 'M' material, 'D' darker material.
 */
final class ItemSprites {

    private static final int SIZE = TextureAtlas.TILE_SIZE;

    private static final int HANDLE = argb(139, 110, 66);
    private static final int HANDLE_DARK = argb(104, 84, 50);

    /** Material palettes {primary, dark} ordered wood, stone, iron, diamond, gold. */
    private static final int[][] TIER_COLORS = {
            {argb(160, 130, 78), argb(120, 96, 56)},
            {argb(140, 140, 140), argb(104, 104, 104)},
            {argb(228, 228, 228), argb(170, 170, 170)},
            {argb(93, 236, 211), argb(48, 182, 158)},
            {argb(252, 222, 80), argb(196, 158, 36)},
    };

    private static final String[] PICKAXE = {
            "................",
            ".....MMMMMM.....",
            "...MM......MM...",
            "..M..........M..",
            ".M........H..M..",
            ".M.......H....M.",
            "M.......H.....M.",
            "M......H......M.",
            "......H.........",
            ".....H..........",
            "....H...........",
            "...H............",
            "..H.............",
            ".H..............",
            "................",
            "................",
    };

    private static final String[] AXE = {
            "................",
            "........MMMM....",
            ".......MMMMMM...",
            ".......MMDDMM...",
            "........H.DMM...",
            ".......H...MM...",
            "......H.........",
            ".....H..........",
            "....H...........",
            "...H............",
            "..H.............",
            ".H..............",
            "................",
            "................",
            "................",
            "................",
    };

    private static final String[] SHOVEL = {
            "...........MMM..",
            "..........MMMMM.",
            "..........MMMMM.",
            "..........MDDDM.",
            ".........H.DDD..",
            "........H.......",
            ".......H........",
            "......H.........",
            ".....H..........",
            "....H...........",
            "...H............",
            "..H.............",
            ".H..............",
            "................",
            "................",
            "................",
    };

    private static final String[] SWORD = {
            "................",
            ".............MM.",
            "............MM..",
            "...........MM...",
            "..........MM....",
            ".........MM.....",
            "........MM......",
            ".......MM.......",
            "......MM........",
            "..DDMMDD........",
            "...H............",
            "..H.............",
            ".H..............",
            "HH..............",
            "................",
            "................",
    };

    private static final String[] HOE = {
            "................",
            ".........MMMM...",
            ".........DM.....",
            ".........H......",
            "........H.......",
            ".......H........",
            "......H.........",
            ".....H..........",
            "....H...........",
            "...H............",
            "..H.............",
            ".H..............",
            "................",
            "................",
            "................",
            "................",
    };

    private static final String[][] TOOL_MASKS = {PICKAXE, AXE, SHOVEL, SWORD, HOE};

    private ItemSprites() {
    }

    static void buildInto(BufferedImage atlas) {
        for (int tier = 0; tier < TIER_COLORS.length; tier++) {
            for (int tool = 0; tool < TOOL_MASKS.length; tool++) {
                setTile(atlas, TextureAtlas.TILE_TOOLS_BASE + tier * 5 + tool,
                        fromMask(TOOL_MASKS[tool], TIER_COLORS[tier][0], TIER_COLORS[tier][1]));
            }
        }
        setTile(atlas, TextureAtlas.TILE_STICK, stick());
        setTile(atlas, TextureAtlas.TILE_COAL, lump(201, 43, 40, 38, 4));
        setTile(atlas, TextureAtlas.TILE_DIAMOND, gem());
        setTile(atlas, TextureAtlas.TILE_IRON_INGOT, ingot(224, 224, 228));
        setTile(atlas, TextureAtlas.TILE_GOLD_INGOT, ingot(250, 216, 74));
        setTile(atlas, TextureAtlas.TILE_REDSTONE_DUST, dustPile());
        // Mob-drop foods and materials.
        setTile(atlas, TextureAtlas.TILE_RAW_PORKCHOP, meat(311, 240, 150, 156, 232, 120, 126));
        setTile(atlas, TextureAtlas.TILE_RAW_BEEF, meat(312, 196, 70, 64, 150, 44, 40));
        setTile(atlas, TextureAtlas.TILE_RAW_CHICKEN, meat(313, 236, 188, 160, 210, 150, 120));
        setTile(atlas, TextureAtlas.TILE_RAW_MUTTON, meat(314, 214, 110, 104, 168, 70, 66));
        setTile(atlas, TextureAtlas.TILE_ROTTEN_FLESH, meat(315, 138, 96, 70, 96, 64, 44));
        setTile(atlas, TextureAtlas.TILE_LEATHER, leather());
        setTile(atlas, TextureAtlas.TILE_FEATHER, feather());
        setTile(atlas, TextureAtlas.TILE_EGG, egg());
        // Cooked foods: browner, seared versions of the raw meats.
        setTile(atlas, TextureAtlas.TILE_COOKED_BEEF, meat(316, 150, 86, 56, 110, 60, 38));
        setTile(atlas, TextureAtlas.TILE_COOKED_PORKCHOP, meat(317, 196, 138, 96, 160, 104, 70));
        setTile(atlas, TextureAtlas.TILE_COOKED_CHICKEN, meat(318, 206, 162, 110, 172, 128, 82));
        setTile(atlas, TextureAtlas.TILE_COOKED_MUTTON, meat(319, 168, 100, 70, 130, 72, 48));
        setTile(atlas, TextureAtlas.TILE_BREAD, bread());
        setTile(atlas, TextureAtlas.TILE_RAW_COD, fish(320, 150, 150, 140, false));
        setTile(atlas, TextureAtlas.TILE_COOKED_COD, fish(321, 196, 168, 120, true));
        setTile(atlas, TextureAtlas.TILE_RAW_SALMON, fish(322, 214, 110, 92, false));
        setTile(atlas, TextureAtlas.TILE_COOKED_SALMON, fish(323, 224, 140, 96, true));
        // Village & trade items.
        setTile(atlas, TextureAtlas.TILE_EMERALD, emerald());
        setTile(atlas, TextureAtlas.TILE_PAPER, paper());
        setTile(atlas, TextureAtlas.TILE_POTATO, lump(340, 196, 158, 96, 5));
        setTile(atlas, TextureAtlas.TILE_CARROT, carrot());
        setTile(atlas, TextureAtlas.TILE_APPLE, apple());
        setTile(atlas, TextureAtlas.TILE_COOKIE, cookie());
        setTile(atlas, TextureAtlas.TILE_NAME_TAG, nameTag());
        setTile(atlas, TextureAtlas.TILE_FLINT, lump(341, 60, 60, 66, 4));
        setTile(atlas, TextureAtlas.TILE_ENDER_PEARL, enderPearl());
        setTile(atlas, TextureAtlas.TILE_SADDLE, saddle());
        setTile(atlas, TextureAtlas.TILE_OAK_SAPLING, sapling());
        // Armor: one tinted sprite per tier and piece (helmet/chest/legs/boots).
        for (ArmorMaterial material : ArmorMaterial.values()) {
            for (ArmorType type : ArmorType.values()) {
                setTile(atlas, TextureAtlas.tileForArmor(material, type),
                        armor(type.ordinal(), material.tintR, material.tintG, material.tintB));
            }
        }
        setTile(atlas, TextureAtlas.TILE_OMINOUS_BANNER, banner());
        setTile(atlas, TextureAtlas.TILE_GOLDEN_APPLE, goldenApple());
        setTile(atlas, TextureAtlas.TILE_POTION, potion());
    }

    /** Faceted green gem (emerald currency). */
    private static int[] emerald() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 2; y <= 13; y++) {
            for (int x = 4; x <= 11; x++) {
                int d = Math.abs(x - 7) + Math.abs(y - 7) / 2;
                if (x >= 5 && x <= 10 && d <= 7) {
                    boolean hi = x <= 7 && y <= 7;
                    px[y * SIZE + x] = hi ? argb(120, 240, 150) : argb(40, 176, 96);
                }
            }
        }
        // Bright facet streak.
        for (int i = 0; i < 4; i++) {
            px[(4 + i) * SIZE + (6 + i)] = argb(180, 255, 200);
        }
        return px;
    }

    /** Pale sheet of paper with a faint fold line. */
    private static int[] paper() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 3; y <= 12; y++) {
            for (int x = 3; x <= 12; x++) {
                px[y * SIZE + x] = (x == 3 || y == 3) ? argb(210, 210, 200)
                        : argb(238, 238, 230);
            }
        }
        for (int y = 4; y <= 11; y++) {
            px[y * SIZE + 8] = argb(214, 214, 206);
        }
        return px;
    }

    /** Orange carrot with a green leafy top. */
    private static int[] carrot() {
        int[] px = new int[SIZE * SIZE];
        for (int i = 0; i < 11; i++) {
            int x = 11 - i;
            int y = 3 + i;
            int width = Math.max(0, 3 - i / 4);
            for (int w = -width; w <= width; w++) {
                px[(y) * SIZE + clampPx(x + w)] = argb(236, 130, 32);
            }
        }
        int leaf = argb(70, 150, 50);
        px[2 * SIZE + 12] = leaf;
        px[1 * SIZE + 11] = leaf;
        px[2 * SIZE + 13] = leaf;
        return px;
    }

    /** Round red apple with a leaf and highlight. */
    private static int[] apple() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 4; y <= 13; y++) {
            for (int x = 3; x <= 12; x++) {
                double dx = (x - 7.5) / 4.5;
                double dy = (y - 9) / 4.5;
                if (dx * dx + dy * dy <= 1.0) {
                    boolean hi = x <= 6 && y <= 8;
                    px[y * SIZE + x] = hi ? argb(232, 90, 80) : argb(196, 40, 40);
                }
            }
        }
        px[3 * SIZE + 8] = argb(110, 70, 40);
        px[2 * SIZE + 9] = argb(70, 150, 50);
        return px;
    }

    /** Speckled brown cookie. */
    private static int[] cookie() {
        Random random = new Random(342);
        int[] px = new int[SIZE * SIZE];
        for (int y = 4; y <= 12; y++) {
            for (int x = 3; x <= 12; x++) {
                double dx = (x - 7.5) / 5.0;
                double dy = (y - 8) / 4.5;
                if (dx * dx + dy * dy <= 1.0) {
                    int n = random.nextInt(20) - 10;
                    px[y * SIZE + x] = argb(clamp(176 + n), clamp(126 + n), clamp(70 + n));
                }
            }
        }
        for (int i = 0; i < 6; i++) {
            int x = 4 + random.nextInt(8);
            int y = 5 + random.nextInt(6);
            px[y * SIZE + x] = argb(70, 46, 28);
        }
        return px;
    }

    /** Name tag: pale label hanging from a short string. */
    private static int[] nameTag() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 6; y <= 10; y++) {
            for (int x = 3; x <= 12; x++) {
                px[y * SIZE + x] = (x == 3 || x == 12 || y == 6 || y == 10)
                        ? argb(150, 130, 90) : argb(220, 206, 168);
            }
        }
        // String up to the tie hole.
        for (int i = 0; i < 4; i++) {
            px[(2 + i) * SIZE + (7 + i)] = argb(120, 120, 120);
        }
        px[8 * SIZE + 4] = argb(90, 80, 56);
        return px;
    }

    /** Glassy teal ender pearl with a pale swirl. */
    private static int[] enderPearl() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 3; y <= 12; y++) {
            for (int x = 3; x <= 12; x++) {
                double dx = (x - 7.5) / 4.8;
                double dy = (y - 7.5) / 4.8;
                if (dx * dx + dy * dy <= 1.0) {
                    boolean hi = x <= 6 && y <= 6;
                    px[y * SIZE + x] = hi ? argb(120, 200, 180) : argb(24, 92, 86);
                }
            }
        }
        px[5 * SIZE + 8] = argb(180, 240, 220);
        px[8 * SIZE + 6] = argb(40, 130, 120);
        return px;
    }

    /** Brown saddle silhouette with a lighter seat. */
    private static int[] saddle() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 6; y <= 11; y++) {
            for (int x = 2; x <= 13; x++) {
                px[y * SIZE + x] = argb(120, 64, 36);
            }
        }
        for (int x = 5; x <= 10; x++) {
            px[5 * SIZE + x] = argb(150, 86, 50);
            px[6 * SIZE + x] = argb(176, 110, 66);
        }
        for (int y = 11; y <= 13; y++) {
            px[y * SIZE + 4] = argb(90, 50, 28);
            px[y * SIZE + 11] = argb(90, 50, 28);
        }
        return px;
    }

    /** Oak sapling: green crown over a thin brown stem. */
    private static int[] sapling() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 9; y <= 13; y++) {
            px[y * SIZE + 8] = argb(110, 80, 44);
        }
        Random random = new Random(343);
        for (int y = 2; y <= 9; y++) {
            for (int x = 4; x <= 12; x++) {
                double dx = (x - 8) / 4.0;
                double dy = (y - 5.5) / 4.0;
                if (dx * dx + dy * dy <= 1.0 && random.nextInt(5) != 0) {
                    int n = random.nextInt(40) - 20;
                    px[y * SIZE + x] = argb(clamp(54 + n / 2), clamp(120 + n), clamp(40 + n / 2));
                }
            }
        }
        return px;
    }

    /**
     * Armor pieces, tinted by tier. Kind matches {@link ArmorType#ordinal()}:
     * 0 = helmet, 1 = chestplate, 2 = leggings, 3 = boots.
     */
    private static int[] armor(int kind, int r, int g, int b) {
        int[] px = new int[SIZE * SIZE];
        int dark = argb(r * 7 / 10, g * 7 / 10, b * 7 / 10);
        int main = argb(r, g, b);
        switch (kind) {
            case 0 -> { // helmet: domed cap with a face gap
                for (int y = 3; y <= 9; y++) {
                    for (int x = 3; x <= 12; x++) {
                        if (y >= 7 && x >= 6 && x <= 9) continue;
                        px[y * SIZE + x] = (y == 3 || x == 3 || x == 12) ? dark : main;
                    }
                }
            }
            case 2 -> { // leggings: waist band over two legs with a centre split
                for (int y = 3; y <= 13; y++) {
                    for (int x = 3; x <= 12; x++) {
                        if (y >= 6 && x >= 7 && x <= 8) continue; // gap between legs
                        boolean edge = x == 3 || x == 12 || y == 3 || y == 13;
                        px[y * SIZE + x] = edge ? dark : main;
                    }
                }
            }
            case 3 -> { // boots: two stubby feet
                for (int y = 8; y <= 13; y++) {
                    for (int x = 3; x <= 12; x++) {
                        if (x >= 7 && x <= 8) continue;
                        px[y * SIZE + x] = (y == 13) ? dark : main;
                    }
                }
            }
            default -> { // chestplate: torso with shoulder tabs
                for (int y = 3; y <= 13; y++) {
                    for (int x = 3; x <= 12; x++) {
                        boolean shoulder = y <= 4 && (x == 3 || x == 12);
                        boolean edge = x == 3 || x == 12 || y == 13;
                        px[y * SIZE + x] = (edge || shoulder) ? dark : main;
                    }
                }
            }
        }
        return px;
    }

    /** Ominous banner: dark cloth on a stick with a pale emblem. */
    private static int[] banner() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 1; y <= 14; y++) {
            px[y * SIZE + 3] = argb(110, 90, 60);
        }
        for (int y = 1; y <= 11; y++) {
            for (int x = 4; x <= 12; x++) {
                px[y * SIZE + x] = argb(40, 44, 52);
            }
        }
        int pale = argb(200, 200, 206);
        for (int x = 6; x <= 10; x++) {
            px[3 * SIZE + x] = pale;
        }
        px[4 * SIZE + 8] = pale;
        px[5 * SIZE + 8] = pale;
        for (int x = 6; x <= 10; x++) {
            px[7 * SIZE + x] = pale;
        }
        return px;
    }

    /** Golden apple: apple shape rendered in gleaming gold. */
    private static int[] goldenApple() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 4; y <= 13; y++) {
            for (int x = 3; x <= 12; x++) {
                double dx = (x - 7.5) / 4.5;
                double dy = (y - 9) / 4.5;
                if (dx * dx + dy * dy <= 1.0) {
                    boolean hi = x <= 6 && y <= 8;
                    px[y * SIZE + x] = hi ? argb(255, 236, 130) : argb(224, 176, 40);
                }
            }
        }
        px[3 * SIZE + 8] = argb(150, 110, 30);
        px[2 * SIZE + 9] = argb(120, 200, 90);
        return px;
    }

    /** Splash potion: round flask of pale liquid with a neck and cork. */
    private static int[] potion() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 6; y <= 13; y++) {
            for (int x = 4; x <= 11; x++) {
                double dx = (x - 7.5) / 4.0;
                double dy = (y - 10) / 4.0;
                if (dx * dx + dy * dy <= 1.0) {
                    px[y * SIZE + x] = argb(150, 170, 170);
                }
            }
        }
        // Neck and cork.
        for (int y = 3; y <= 6; y++) {
            px[y * SIZE + 7] = argb(170, 190, 190);
            px[y * SIZE + 8] = argb(170, 190, 190);
        }
        px[2 * SIZE + 7] = argb(140, 100, 60);
        px[2 * SIZE + 8] = argb(140, 100, 60);
        return px;
    }

    private static int clampPx(int v) {
        return v < 0 ? 0 : Math.min(v, SIZE - 1);
    }

    /** Rounded golden loaf with a darker crust outline. */
    private static int[] bread() {
        Random random = new Random(330);
        int[] px = new int[SIZE * SIZE];
        for (int y = 4; y <= 11; y++) {
            for (int x = 2; x <= 13; x++) {
                double dx = (x - 7.5) / 6.5;
                double dy = (y - 7.5) / 4.0;
                if (dx * dx + dy * dy <= 1.0) {
                    int n = random.nextInt(24) - 12;
                    boolean crust = dx * dx + dy * dy >= 0.72;
                    px[y * SIZE + x] = crust ? argb(150, 96, 44)
                            : argb(clamp(206 + n), clamp(160 + n), clamp(90 + n));
                }
            }
        }
        // A few diagonal score marks on top.
        for (int i = 0; i < 3; i++) {
            int sx = 5 + i * 3;
            px[5 * SIZE + sx] = argb(150, 96, 44);
            px[6 * SIZE + sx + 1] = argb(150, 96, 44);
        }
        return px;
    }

    /** Sideways fish silhouette with a tail; cooked variant is warmer. */
    private static int[] fish(long seed, int r, int g, int b, boolean cooked) {
        Random random = new Random(seed);
        int[] px = new int[SIZE * SIZE];
        for (int y = 5; y <= 10; y++) {
            for (int x = 4; x <= 12; x++) {
                double dx = (x - 8) / 4.5;
                double dy = (y - 7.5) / 2.6;
                if (dx * dx + dy * dy <= 1.0) {
                    int n = random.nextInt(20) - 10;
                    px[y * SIZE + x] = argb(clamp(r + n), clamp(g + n), clamp(b + n));
                }
            }
        }
        // Tail fin.
        int tail = cooked ? argb(r - 30, g - 30, b - 20) : argb(r - 40, g - 40, b - 30);
        px[6 * SIZE + 3] = tail;
        px[7 * SIZE + 3] = tail;
        px[8 * SIZE + 3] = tail;
        px[7 * SIZE + 2] = tail;
        // Eye.
        px[7 * SIZE + 11] = argb(20, 20, 20);
        return px;
    }

    /** Rounded slab of meat: light top half, darker bottom, speckled. */
    private static int[] meat(long seed, int lr, int lg, int lb, int dr, int dg, int db) {
        Random random = new Random(seed);
        int[] px = new int[SIZE * SIZE];
        for (int y = 3; y <= 12; y++) {
            for (int x = 2; x <= 13; x++) {
                double dx = x - 7.5;
                double dy = y - 7.5;
                if (dx * dx * 0.8 + dy * dy <= 28 + random.nextInt(4)) {
                    boolean top = y < 8;
                    int n = random.nextInt(24) - 12;
                    px[y * SIZE + x] = top ? argb(lr + n, lg + n, lb + n)
                            : argb(dr + n, dg + n, db + n);
                }
            }
        }
        return px;
    }

    private static int[] leather() {
        Random random = new Random(401);
        int[] px = new int[SIZE * SIZE];
        for (int y = 3; y <= 12; y++) {
            for (int x = 3; x <= 12; x++) {
                int n = random.nextInt(22) - 11;
                px[y * SIZE + x] = (x == 3 || x == 12 || y == 3 || y == 12)
                        ? argb(120, 78, 40) : argb(170 + n, 110 + n, 58 + n);
            }
        }
        return px;
    }

    private static int[] feather() {
        int[] px = new int[SIZE * SIZE];
        for (int i = 0; i < 12; i++) {
            int x = 5 + i / 2;
            int y = 13 - i;
            int shade = i % 2 == 0 ? 255 : 215;
            px[y * SIZE + x] = argb(shade, shade, shade);
            if (i > 2 && i < 11) {
                px[y * SIZE + x - 1] = argb(shade - 30, shade - 30, shade - 30);
            }
        }
        return px;
    }

    private static int[] egg() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 4; y <= 12; y++) {
            for (int x = 5; x <= 11; x++) {
                double dx = (x - 8) / 3.2;
                double dy = (y - 8.5) / 4.2;
                if (dx * dx + dy * dy <= 1.0) {
                    boolean hi = x <= 7 && y <= 7;
                    px[y * SIZE + x] = hi ? argb(245, 240, 224) : argb(224, 214, 192);
                }
            }
        }
        return px;
    }

    private static int[] fromMask(String[] mask, int material, int materialDark) {
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                switch (mask[y].charAt(x)) {
                    case 'M' -> px[y * SIZE + x] = material;
                    case 'D' -> px[y * SIZE + x] = materialDark;
                    case 'H' -> px[y * SIZE + x] = (x + y) % 3 == 0 ? HANDLE_DARK : HANDLE;
                    default -> px[y * SIZE + x] = 0;
                }
            }
        }
        return px;
    }

    private static int[] stick() {
        int[] px = new int[SIZE * SIZE];
        for (int i = 0; i < 9; i++) {
            int x = 4 + i;
            int y = 12 - i;
            px[y * SIZE + x] = HANDLE;
            px[y * SIZE + x + 1] = i % 3 == 0 ? HANDLE_DARK : HANDLE;
        }
        return px;
    }

    /** Rough rounded blob with per-pixel brightness noise (coal). */
    private static int[] lump(long seed, int r, int g, int b, int radius) {
        Random random = new Random(seed);
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double dx = x - 7.5;
                double dy = y - 8;
                if (dx * dx + dy * dy * 1.3 <= radius * radius + random.nextInt(3)) {
                    int d = random.nextInt(25) - 12;
                    px[y * SIZE + x] = argb(r + d, g + d, b + d);
                }
            }
        }
        return px;
    }

    private static int[] gem() {
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int d = Math.abs(x - 8) + Math.abs(y - 8);
                if (d <= 5) {
                    if (y < 8) {
                        px[y * SIZE + x] = d >= 4 ? argb(180, 255, 244) : argb(120, 240, 220);
                    } else {
                        px[y * SIZE + x] = d >= 4 ? argb(60, 190, 168) : argb(93, 236, 211);
                    }
                }
            }
        }
        return px;
    }

    private static int[] ingot(int r, int g, int b) {
        int[] px = new int[SIZE * SIZE];
        for (int y = 5; y <= 10; y++) {
            int offset = 10 - y;
            for (int x = 2 + offset; x <= 10 + offset; x++) {
                if (y == 5) {
                    px[y * SIZE + x] = argb(Math.min(255, r + 25), Math.min(255, g + 25), Math.min(255, b + 25));
                } else if (y == 10 || x == 2 + offset) {
                    px[y * SIZE + x] = argb(r * 7 / 10, g * 7 / 10, b * 7 / 10);
                } else {
                    px[y * SIZE + x] = argb(r, g, b);
                }
            }
        }
        return px;
    }

    private static int[] dustPile() {
        Random random = new Random(207);
        int[] px = new int[SIZE * SIZE];
        for (int i = 0; i < 46; i++) {
            int x = 3 + random.nextInt(10);
            // Pile is taller near the center column.
            int maxHeight = Math.max(2, 7 - Math.abs(x - 8));
            int y = 13 - random.nextInt(maxHeight);
            int d = random.nextInt(60) - 30;
            px[y * SIZE + x] = argb(Math.max(120, 220 + d), 30, 30);
        }
        return px;
    }

    private static void setTile(BufferedImage atlas, int tile, int[] pixels) {
        int tx = (tile % TextureAtlas.TILES_PER_ROW) * SIZE;
        int ty = (tile / TextureAtlas.TILES_PER_ROW) * SIZE;
        atlas.setRGB(tx, ty, SIZE, SIZE, pixels, 0, SIZE);
    }

    private static int argb(int r, int g, int b) {
        return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : Math.min(v, 255);
    }
}
