package com.minecraft.util;

import java.util.Random;

/**
 * 2D Perlin noise with a seed-shuffled permutation table.
 * Deterministic: the same seed always produces the same field.
 */
public class Noise {

    private final int[] p = new int[512];

    public Noise(long seed) {
        int[] perm = new int[256];
        for (int i = 0; i < 256; i++) {
            perm[i] = i;
        }
        Random random = new Random(seed);
        for (int i = 255; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = perm[i];
            perm[i] = perm[j];
            perm[j] = tmp;
        }
        for (int i = 0; i < 256; i++) {
            p[i] = perm[i];
            p[i + 256] = perm[i];
        }
    }

    /** Single octave, roughly in [-1, 1]. */
    public double noise(double x, double y) {
        int xi = MathUtil.floor(x);
        int yi = MathUtil.floor(y);
        double xf = x - xi;
        double yf = y - yi;
        int X = xi & 255;
        int Y = yi & 255;

        double u = fade(xf);
        double v = fade(yf);

        int aa = p[p[X] + Y];
        int ab = p[p[X] + Y + 1];
        int ba = p[p[X + 1] + Y];
        int bb = p[p[X + 1] + Y + 1];

        double x1 = MathUtil.lerp(grad(aa, xf, yf), grad(ba, xf - 1, yf), u);
        double x2 = MathUtil.lerp(grad(ab, xf, yf - 1), grad(bb, xf - 1, yf - 1), u);
        return MathUtil.lerp(x1, x2, v);
    }

    /** Fractal Brownian motion: sum of octaves, normalized to roughly [-1, 1]. */
    public double fbm(double x, double y, int octaves) {
        double sum = 0;
        double amplitude = 1;
        double frequency = 1;
        double norm = 0;
        for (int i = 0; i < octaves; i++) {
            sum += noise(x * frequency, y * frequency) * amplitude;
            norm += amplitude;
            amplitude *= 0.5;
            frequency *= 2;
        }
        return sum / norm;
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static double grad(int hash, double x, double y) {
        return switch (hash & 7) {
            case 0 -> x + y;
            case 1 -> x - y;
            case 2 -> -x + y;
            case 3 -> -x - y;
            case 4 -> x;
            case 5 -> -x;
            case 6 -> y;
            default -> -y;
        };
    }
}
