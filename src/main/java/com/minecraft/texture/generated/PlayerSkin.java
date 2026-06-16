package com.minecraft.texture.generated;

import java.util.Random;

/**
 * Procedural default player skin, laid out in the modern 64x64 Java Edition UV
 * map (separate left/right limbs plus a transparent hat overlay) so the skin
 * editor and the player model both read from one canonical {@code int[]} of
 * ARGB pixels. The look is the classic Steve-like avatar: skin-tone head and
 * arms, cyan shirt, blue legs, brown hair, and a simple face.
 *
 * <p>Box unwrap per part at texture offset {@code (u, v)} with pixel dims
 * {@code w x h x d}: top {@code (u+d, v)}, bottom {@code (u+d+w, v)}, then on
 * the row below right {@code (u, v+d)}, front {@code (u+d, v+d)},
 * left {@code (u+d+w, v+d)}, back {@code (u+d+w+d, v+d)} — matching
 * {@link MobSkins} and the renderer's box UVs.</p>
 */
public final class PlayerSkin {

    public static final int SIZE = 64;
    public static final int PIXELS = SIZE * SIZE;

    private PlayerSkin() {
    }

    /** A fresh copy of the default skin as 64x64 ARGB pixels (row-major). */
    public static int[] defaultPixels() {
        int[] px = new int[PIXELS];
        Random random = new Random(401);

        // Limbs and torso (hat layer left fully transparent).
        boxFaces(px, random, 0, 0, 8, 8, 8, 224, 172, 138, 6);    // head: skin tone
        boxFaces(px, random, 16, 16, 8, 12, 4, 60, 138, 160, 8);  // body: cyan shirt
        boxFaces(px, random, 40, 16, 4, 12, 4, 224, 172, 138, 6); // right arm: skin
        boxFaces(px, random, 32, 48, 4, 12, 4, 224, 172, 138, 6); // left arm: skin
        boxFaces(px, random, 0, 16, 4, 12, 4, 58, 70, 132, 8);    // right leg: jeans
        boxFaces(px, random, 16, 48, 4, 12, 4, 58, 70, 132, 8);   // left leg: jeans

        // Brown hair across the scalp (head top face) and a short front fringe.
        int hair = argb(86, 56, 30);
        fill(px, 8, 0, 8, 8, hair);              // scalp = head top rect (8,0)
        for (int x = 0; x < 8; x++) {
            px[(8 + 0) * SIZE + (8 + x)] = hair;  // fringe row 1 of front face
            px[(8 + 1) * SIZE + (8 + x)] = hair;  // fringe row 2
        }

        // Eyes and mouth on the head's front rect at (8, 8).
        int white = argb(238, 238, 238);
        int pupil = argb(60, 90, 150);
        set(px, 8 + 2, 8 + 4, white);
        set(px, 8 + 2, 8 + 4, pupil);
        set(px, 8 + 5, 8 + 4, pupil);
        int mouth = argb(150, 96, 84);
        set(px, 8 + 3, 8 + 6, mouth);
        set(px, 8 + 4, 8 + 6, mouth);
        return px;
    }

    private static int argb(int r, int g, int b) {
        return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : Math.min(v, 255);
    }

    private static void set(int[] px, int x, int y, int color) {
        if (x >= 0 && x < SIZE && y >= 0 && y < SIZE) {
            px[y * SIZE + x] = color;
        }
    }

    private static void fill(int[] px, int x, int y, int w, int h, int color) {
        for (int iy = y; iy < y + h; iy++) {
            for (int ix = x; ix < x + w; ix++) {
                set(px, ix, iy, color);
            }
        }
    }

    private static void noiseRect(int[] px, Random random,
                                  int x, int y, int w, int h, int r, int g, int b, int spread) {
        for (int iy = y; iy < y + h; iy++) {
            for (int ix = x; ix < x + w; ix++) {
                int d = random.nextInt(spread * 2 + 1) - spread;
                set(px, ix, iy, argb(r + d, g + d, b + d));
            }
        }
    }

    /** Fills all six face rects of a box in the modern layout. */
    private static void boxFaces(int[] px, Random random, int u, int v,
                                 int w, int h, int d, int r, int g, int b, int spread) {
        noiseRect(px, random, u + d, v, w, d, r, g, b, spread);             // top
        noiseRect(px, random, u + d + w, v, w, d, r, g, b, spread);         // bottom
        noiseRect(px, random, u, v + d, d, h, r, g, b, spread);             // right (-x)
        noiseRect(px, random, u + d, v + d, w, h, r, g, b, spread);         // front (-z)
        noiseRect(px, random, u + d + w, v + d, d, h, r, g, b, spread);     // left (+x)
        noiseRect(px, random, u + d + w + d, v + d, w, h, r, g, b, spread); // back (+z)
    }
}
