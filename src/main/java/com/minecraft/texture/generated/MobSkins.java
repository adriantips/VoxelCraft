package com.minecraft.texture.generated;

import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Procedural 64x64 mob skins. Box texture layout per box at offset (u,v)
 * with pixel dims w x h x d:
 *
 * <pre>
 *           u+d      u+d+w
 *   v        [ top ][bottom]
 *   v+d  [-x][ -z  ][  +x  ][ +z ]
 * </pre>
 *
 * {@code EntityRenderer} builds its box UVs with the same rule, so painter
 * and mesh stay in sync. Layouts used here:
 * humanoid/creeper — head (0,0) 8x8x8, body (16,16) 8x12x4,
 * arm (40,16) 4x12x4 (2x12x2 for skeletons), leg (0,16) 4x12x4
 * (4x6x4 creeper, 2x12x2 skeleton); pig — head (0,0) 8x8x8,
 * body (0,16) 10x8x16, leg (0,40) 4x6x4. Arrow art is a 12x3 strip at (0,0).
 */
public final class MobSkins {

    public static final int SIZE = 64;

    private MobSkins() {
    }

    private static BufferedImage blank() {
        return new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
    }

    private static int argb(int r, int g, int b) {
        return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : Math.min(v, 255);
    }

    private static void noiseRect(BufferedImage img, Random random,
                                  int x, int y, int w, int h, int r, int g, int b, int spread) {
        for (int iy = y; iy < y + h; iy++) {
            for (int ix = x; ix < x + w; ix++) {
                int d = random.nextInt(spread * 2 + 1) - spread;
                img.setRGB(ix, iy, argb(r + d, g + d, b + d));
            }
        }
    }

    /** Fills all six face rects of a box in the layout described above. */
    private static void boxFaces(BufferedImage img, Random random, int u, int v,
                                 int w, int h, int d, int r, int g, int b, int spread) {
        noiseRect(img, random, u + d, v, w, d, r, g, b, spread);           // top
        noiseRect(img, random, u + d + w, v, w, d, r, g, b, spread);       // bottom
        noiseRect(img, random, u, v + d, d, h, r, g, b, spread);           // -x
        noiseRect(img, random, u + d, v + d, w, h, r, g, b, spread);       // -z (front)
        noiseRect(img, random, u + d + w, v + d, d, h, r, g, b, spread);   // +x
        noiseRect(img, random, u + d + w + d, v + d, w, h, r, g, b, spread); // +z (back)
    }

    /** Steve-like avatar for other players: skin head, cyan shirt, blue legs. */
    public static BufferedImage player() {
        BufferedImage img = blank();
        Random random = new Random(401);
        boxFaces(img, random, 0, 0, 8, 8, 8, 224, 172, 138, 6);   // head: skin tone
        boxFaces(img, random, 16, 16, 8, 12, 4, 60, 138, 160, 8); // body: cyan shirt
        boxFaces(img, random, 40, 16, 4, 12, 4, 224, 172, 138, 6); // arms: skin
        boxFaces(img, random, 0, 16, 4, 12, 4, 58, 70, 132, 8);   // legs: blue jeans
        // Brown hair across the top of the head (top + front fringe).
        int hair = argb(86, 56, 30);
        noiseRect(img, random, 8, 0, 8, 8, 86, 56, 30, 8);        // scalp (top face)
        for (int x = 0; x < 8; x++) {
            img.setRGB(8 + x, 8, hair);
            img.setRGB(8 + x, 8 + 1, hair);
        }
        // Eyes and mouth on the head front rect at (8, 8).
        int eye = argb(255, 255, 255);
        int pupil = argb(60, 90, 150);
        img.setRGB(8 + 2, 8 + 4, eye);
        img.setRGB(8 + 2, 8 + 4, pupil);
        img.setRGB(8 + 5, 8 + 4, pupil);
        int mouth = argb(150, 96, 84);
        img.setRGB(8 + 3, 8 + 6, mouth);
        img.setRGB(8 + 4, 8 + 6, mouth);
        return img;
    }

    public static BufferedImage zombie() {
        BufferedImage img = blank();
        Random random = new Random(301);
        boxFaces(img, random, 0, 0, 8, 8, 8, 96, 150, 80, 14);    // head: green skin
        boxFaces(img, random, 16, 16, 8, 12, 4, 44, 98, 121, 10); // body: teal shirt
        boxFaces(img, random, 40, 16, 4, 12, 4, 96, 150, 80, 14); // arms: skin
        boxFaces(img, random, 0, 16, 4, 12, 4, 58, 52, 96, 10);   // legs: dark pants
        // Face on the head's front rect at (8, 8): sunken black eyes, dark mouth.
        int black = argb(20, 26, 18);
        img.setRGB(8 + 2, 8 + 4, black);
        img.setRGB(8 + 5, 8 + 4, black);
        int mouth = argb(58, 92, 48);
        img.setRGB(8 + 3, 8 + 6, mouth);
        img.setRGB(8 + 4, 8 + 6, mouth);
        img.setRGB(8 + 4, 8 + 7, mouth);
        return img;
    }

    public static BufferedImage skeleton() {
        BufferedImage img = blank();
        Random random = new Random(302);
        boxFaces(img, random, 0, 0, 8, 8, 8, 201, 201, 191, 8);   // skull
        boxFaces(img, random, 16, 16, 8, 12, 4, 201, 201, 191, 8); // ribcage area
        boxFaces(img, random, 40, 16, 2, 12, 2, 192, 192, 182, 8); // arm bones
        boxFaces(img, random, 0, 16, 2, 12, 2, 192, 192, 182, 8);  // leg bones
        int dark = argb(72, 72, 66);
        // Skull face at (8, 8): square eye sockets and a nose notch.
        img.setRGB(8 + 1, 8 + 3, dark);
        img.setRGB(8 + 2, 8 + 3, dark);
        img.setRGB(8 + 5, 8 + 3, dark);
        img.setRGB(8 + 6, 8 + 3, dark);
        img.setRGB(8 + 3, 8 + 5, dark);
        img.setRGB(8 + 4, 8 + 5, dark);
        // Rib shadows: alternating columns on the body front at (20, 28).
        for (int x = 0; x < 8; x += 2) {
            for (int y = 2; y < 10; y++) {
                img.setRGB(20 + x, 28 + y, argb(150, 150, 140));
            }
        }
        return img;
    }

    public static BufferedImage creeper() {
        BufferedImage img = blank();
        Random random = new Random(303);
        int[][] greens = {{88, 176, 80}, {52, 128, 46}, {130, 204, 110}};
        // Blotchy camo: paint every used rect, then re-blotch.
        boxFaces(img, random, 0, 0, 8, 8, 8, 88, 176, 80, 18);
        boxFaces(img, random, 16, 16, 8, 12, 4, 88, 176, 80, 18);
        boxFaces(img, random, 0, 16, 4, 6, 4, 88, 176, 80, 18);
        Random blotch = new Random(304);
        for (int i = 0; i < 260; i++) {
            int x = blotch.nextInt(SIZE);
            int y = blotch.nextInt(40);
            if ((img.getRGB(x, y) >>> 24) == 0) {
                continue;
            }
            int[] c = greens[blotch.nextInt(greens.length)];
            img.setRGB(x, y, argb(c[0], c[1], c[2]));
        }
        // The face at (8, 8).
        int black = argb(18, 24, 18);
        int[][] face = {
                {1, 2}, {2, 2}, {5, 2}, {6, 2},
                {1, 3}, {2, 3}, {5, 3}, {6, 3},
                {3, 4}, {4, 4},
                {2, 5}, {3, 5}, {4, 5}, {5, 5},
                {2, 6}, {3, 6}, {4, 6}, {5, 6},
                {2, 7}, {5, 7},
        };
        for (int[] p : face) {
            img.setRGB(8 + p[0], 8 + p[1], black);
        }
        return img;
    }

    public static BufferedImage pig() {
        BufferedImage img = blank();
        Random random = new Random(305);
        boxFaces(img, random, 0, 0, 8, 8, 8, 238, 170, 162, 10);   // head
        boxFaces(img, random, 0, 16, 10, 8, 16, 238, 170, 162, 10); // body
        boxFaces(img, random, 0, 40, 4, 6, 4, 230, 160, 152, 10);  // legs
        // Face at (8, 8): eyes and a brighter snout with nostrils.
        int white = argb(245, 245, 245);
        int black = argb(30, 30, 30);
        img.setRGB(8 + 1, 8 + 3, white);
        img.setRGB(8 + 2, 8 + 3, black);
        img.setRGB(8 + 5, 8 + 3, black);
        img.setRGB(8 + 6, 8 + 3, white);
        for (int y = 5; y <= 7; y++) {
            for (int x = 2; x <= 5; x++) {
                img.setRGB(8 + x, 8 + y, argb(255, 192, 180));
            }
        }
        int nostril = argb(150, 80, 80);
        img.setRGB(8 + 2, 8 + 6, nostril);
        img.setRGB(8 + 5, 8 + 6, nostril);
        return img;
    }

    /** Pink-skinned zombie variant: rotten green tunic, brown legs. */
    public static BufferedImage zombiePigman() {
        BufferedImage img = blank();
        Random random = new Random(306);
        int pr = 224;
        int pg = 138;
        int pb = 136;
        boxFaces(img, random, 0, 0, 8, 8, 8, pr, pg, pb, 12);     // head: pink
        boxFaces(img, random, 16, 16, 8, 12, 4, 96, 124, 96, 10); // body: rotten tunic
        boxFaces(img, random, 40, 16, 4, 12, 4, pr, pg, pb, 12);  // arms: pink
        boxFaces(img, random, 0, 16, 4, 12, 4, 92, 72, 60, 10);   // legs: brown
        int black = argb(40, 18, 18);
        img.setRGB(8 + 2, 8 + 4, black);
        img.setRGB(8 + 5, 8 + 4, black);
        int snout = argb(255, 172, 166);
        img.setRGB(8 + 3, 8 + 6, snout);
        img.setRGB(8 + 4, 8 + 6, snout);
        return img;
    }

    /**
     * Cow/sheep share this "mammal" layout: head (0,0) 6x6x6,
     * body (0,16) 8x10x12, leg (0,40) 4x8x4 (all four legs share the rect).
     */
    public static BufferedImage cow() {
        BufferedImage img = blank();
        Random random = new Random(307);
        boxFaces(img, random, 0, 0, 6, 6, 6, 70, 54, 40, 8);    // head: dark brown
        boxFaces(img, random, 0, 16, 8, 10, 12, 96, 74, 54, 10); // body: brown
        boxFaces(img, random, 0, 40, 4, 8, 4, 60, 46, 36, 8);   // legs: dark
        // White patches splattered over the body rects.
        Random patch = new Random(308);
        for (int i = 0; i < 90; i++) {
            int x = patch.nextInt(40);
            int y = 16 + patch.nextInt(22);
            if ((img.getRGB(x, y) >>> 24) == 0) continue;
            img.setRGB(x, y, argb(222, 218, 210));
        }
        // Face on the head front rect at (6, 6): eyes + muzzle.
        img.setRGB(6 + 1, 6 + 2, argb(20, 16, 14));
        img.setRGB(6 + 4, 6 + 2, argb(20, 16, 14));
        for (int x = 2; x <= 3; x++) {
            img.setRGB(6 + x, 6 + 4, argb(150, 120, 110));
        }
        return img;
    }

    public static BufferedImage sheep() {
        BufferedImage img = blank();
        Random random = new Random(309);
        // Woolly cream body, bare tan head and legs.
        boxFaces(img, random, 0, 0, 6, 6, 6, 224, 206, 188, 6);  // head
        boxFaces(img, random, 0, 16, 8, 10, 12, 232, 232, 224, 14); // wool body
        boxFaces(img, random, 0, 40, 4, 8, 4, 210, 196, 178, 6); // legs
        img.setRGB(6 + 1, 6 + 2, argb(40, 34, 30));
        img.setRGB(6 + 4, 6 + 2, argb(40, 34, 30));
        return img;
    }

    /**
     * Chicken layout: head (0,0) 4x4x3, body (0,16) 6x8x6,
     * leg (26,0) 2x3x2, wing (24,16) 1x4x6.
     */
    public static BufferedImage chicken() {
        BufferedImage img = blank();
        Random random = new Random(310);
        boxFaces(img, random, 0, 0, 4, 4, 3, 238, 238, 230, 4);  // head
        boxFaces(img, random, 0, 16, 6, 8, 6, 244, 244, 238, 6); // body
        boxFaces(img, random, 26, 0, 2, 3, 2, 226, 170, 60, 4);  // legs: orange
        boxFaces(img, random, 24, 16, 1, 4, 6, 230, 230, 222, 6); // wings
        // Beak + eyes on head front (4, 3).
        img.setRGB(4 + 1, 3 + 1, argb(24, 24, 20));
        img.setRGB(4 + 2, 3 + 1, argb(24, 24, 20));
        img.setRGB(4 + 1, 3 + 2, argb(226, 150, 40));
        img.setRGB(4 + 2, 3 + 2, argb(226, 150, 40));
        // Red comb on top.
        img.setRGB(4 + 1, 0 + 1, argb(196, 50, 44));
        img.setRGB(4 + 2, 0 + 1, argb(196, 50, 44));
        return img;
    }

    /**
     * Spider layout: head (0,0) 8x8x8, body (0,18) 10x8x12,
     * leg (0,40) 10x2x2 (all eight share the rect).
     */
    public static BufferedImage spider() {
        BufferedImage img = blank();
        Random random = new Random(311);
        boxFaces(img, random, 0, 0, 8, 8, 8, 46, 38, 34, 8);    // cephalothorax
        boxFaces(img, random, 0, 18, 10, 8, 12, 36, 30, 28, 8);  // abdomen
        boxFaces(img, random, 0, 40, 10, 2, 2, 30, 24, 22, 4);   // legs
        // Eight red eyes on the head front rect at (8, 8).
        int eye = argb(190, 40, 36);
        int[][] eyes = {{2, 2}, {3, 2}, {5, 2}, {6, 2}, {2, 4}, {5, 4}, {3, 5}, {4, 5}};
        for (int[] e : eyes) {
            img.setRGB(8 + e[0], 8 + e[1], eye);
        }
        return img;
    }

    /** Slime layout: a single 8x8x8 cube at (0,0). */
    public static BufferedImage slime() {
        BufferedImage img = blank();
        Random random = new Random(312);
        boxFaces(img, random, 0, 0, 8, 8, 8, 110, 196, 96, 16);
        // Mouth + eyes on the front rect (8, 8).
        int dark = argb(70, 130, 60);
        img.setRGB(8 + 2, 8 + 3, dark);
        img.setRGB(8 + 5, 8 + 3, dark);
        for (int x = 2; x <= 5; x++) {
            img.setRGB(8 + x, 8 + 6, dark);
        }
        return img;
    }

    /** Villager: tan face with a big nose, brown robe, bare forearms. */
    public static BufferedImage villager() {
        BufferedImage img = blank();
        Random random = new Random(320);
        boxFaces(img, random, 0, 0, 8, 8, 8, 200, 156, 124, 8);   // head
        boxFaces(img, random, 16, 16, 8, 12, 4, 120, 84, 56, 8);  // body: brown robe
        boxFaces(img, random, 40, 16, 4, 12, 4, 120, 84, 56, 8);  // arms
        boxFaces(img, random, 0, 16, 4, 12, 4, 92, 64, 42, 8);    // legs
        // Face at (8, 8): brow, eyes and a protruding nose strip.
        int dark = argb(60, 44, 36);
        img.setRGB(8 + 2, 8 + 3, dark);
        img.setRGB(8 + 5, 8 + 3, dark);
        int nose = argb(176, 130, 100);
        for (int y = 3; y <= 6; y++) {
            img.setRGB(8 + 3, 8 + y, nose);
            img.setRGB(8 + 4, 8 + y, nose);
        }
        // Crossed-arms robe band.
        for (int x = 0; x < 8; x++) {
            img.setRGB(20 + x, 30, argb(90, 62, 40));
        }
        return img;
    }

    /** Iron golem: weathered grey iron with faint vine streaks (humanoid UV). */
    public static BufferedImage ironGolem() {
        BufferedImage img = blank();
        Random random = new Random(321);
        boxFaces(img, random, 0, 0, 8, 8, 8, 188, 184, 174, 10);   // head
        boxFaces(img, random, 16, 16, 8, 12, 4, 198, 194, 184, 12); // body
        boxFaces(img, random, 40, 16, 4, 12, 4, 176, 172, 162, 10); // arms
        boxFaces(img, random, 0, 16, 4, 12, 4, 170, 166, 156, 10);  // legs
        // Mossy vine flecks over the torso.
        Random vine = new Random(322);
        for (int i = 0; i < 40; i++) {
            int x = 16 + vine.nextInt(24);
            int y = 16 + vine.nextInt(16);
            img.setRGB(x, y, argb(70, 110, 50));
        }
        int dark = argb(70, 70, 66);
        img.setRGB(8 + 2, 8 + 4, dark);
        img.setRGB(8 + 5, 8 + 4, dark);
        for (int y = 5; y <= 7; y++) {
            img.setRGB(8 + 3, 8 + y, argb(150, 146, 138)); // long nose plate
            img.setRGB(8 + 4, 8 + y, argb(150, 146, 138));
        }
        return img;
    }

    /** Pillager: pale grey skin, dark green tunic, grey arms and legs. */
    public static BufferedImage pillager() {
        BufferedImage img = blank();
        Random random = new Random(323);
        boxFaces(img, random, 0, 0, 8, 8, 8, 150, 156, 150, 8);    // head
        boxFaces(img, random, 16, 16, 8, 12, 4, 70, 84, 70, 8);    // body: tunic
        boxFaces(img, random, 40, 16, 4, 12, 4, 60, 72, 60, 8);    // arms
        boxFaces(img, random, 0, 16, 4, 12, 4, 56, 56, 60, 8);     // legs
        int dark = argb(40, 30, 30);
        img.setRGB(8 + 2, 8 + 3, dark);
        img.setRGB(8 + 5, 8 + 3, dark);
        int nose = argb(120, 126, 120);
        for (int y = 3; y <= 6; y++) {
            img.setRGB(8 + 3, 8 + y, nose);
            img.setRGB(8 + 4, 8 + y, nose);
        }
        return img;
    }

    /** Vindicator: like a pillager but in a darker grey overcoat. */
    public static BufferedImage vindicator() {
        BufferedImage img = blank();
        Random random = new Random(324);
        boxFaces(img, random, 0, 0, 8, 8, 8, 150, 156, 150, 8);    // head
        boxFaces(img, random, 16, 16, 8, 12, 4, 60, 62, 66, 8);    // body: grey coat
        boxFaces(img, random, 40, 16, 4, 12, 4, 52, 54, 58, 8);    // arms
        boxFaces(img, random, 0, 16, 4, 12, 4, 44, 44, 48, 8);     // legs
        int dark = argb(40, 30, 30);
        img.setRGB(8 + 2, 8 + 3, dark);
        img.setRGB(8 + 5, 8 + 3, dark);
        int nose = argb(120, 126, 120);
        for (int y = 3; y <= 6; y++) {
            img.setRGB(8 + 3, 8 + y, nose);
            img.setRGB(8 + 4, 8 + y, nose);
        }
        // White shirt stripe under the open coat.
        for (int y = 30; y <= 38; y++) {
            img.setRGB(27, y, argb(210, 210, 206));
            img.setRGB(28, y, argb(210, 210, 206));
        }
        return img;
    }

    /** Zombie villager: rotten green skin under the villager's brown robe. */
    public static BufferedImage zombieVillager() {
        BufferedImage img = blank();
        Random random = new Random(325);
        boxFaces(img, random, 0, 0, 8, 8, 8, 106, 140, 86, 12);   // head: green
        boxFaces(img, random, 16, 16, 8, 12, 4, 120, 84, 56, 8);  // body: robe
        boxFaces(img, random, 40, 16, 4, 12, 4, 106, 140, 86, 12); // arms: green
        boxFaces(img, random, 0, 16, 4, 12, 4, 92, 64, 42, 8);     // legs: robe
        int dark = argb(22, 32, 18);
        img.setRGB(8 + 2, 8 + 4, dark);
        img.setRGB(8 + 5, 8 + 4, dark);
        int nose = argb(92, 120, 72);
        for (int y = 4; y <= 6; y++) {
            img.setRGB(8 + 3, 8 + y, nose);
            img.setRGB(8 + 4, 8 + y, nose);
        }
        return img;
    }

    /** 12x3 arrow strip at (0,0): gray tip, brown shaft, pale fletching. */
    public static BufferedImage arrow() {
        BufferedImage img = blank();
        for (int x = 0; x < 12; x++) {
            int color;
            if (x < 3) {
                color = argb(130, 130, 134);
            } else if (x < 9) {
                color = argb(98, 72, 40);
            } else {
                color = argb(228, 228, 224);
            }
            img.setRGB(x, 1, color);
        }
        // Tip point and feather barbs.
        img.setRGB(0, 0, argb(160, 160, 164));
        img.setRGB(0, 2, argb(160, 160, 164));
        img.setRGB(9, 0, argb(228, 228, 224));
        img.setRGB(10, 0, argb(228, 228, 224));
        img.setRGB(9, 2, argb(228, 228, 224));
        img.setRGB(10, 2, argb(228, 228, 224));
        return img;
    }
}
