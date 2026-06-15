package com.minecraft.entity;

/**
 * Experience level maths with vanilla thresholds. {@link #totalForLevel(int)}
 * is the cumulative XP needed to reach a level; a lookup table covers 0-39 and
 * the piecewise formula covers higher levels.
 */
public final class Xp {

    private static final int[] TABLE = new int[40];

    static {
        for (int n = 0; n < TABLE.length; n++) {
            TABLE[n] = (int) formula(n);
        }
    }

    private Xp() {
    }

    private static double formula(int n) {
        if (n <= 16) {
            return n * n + 6.0 * n;
        }
        if (n <= 31) {
            return 2.5 * n * n - 40.5 * n + 360;
        }
        return 4.5 * n * n - 162.5 * n + 2220;
    }

    /** Cumulative experience points required to reach level {@code n}. */
    public static int totalForLevel(int n) {
        if (n <= 0) {
            return 0;
        }
        return n < TABLE.length ? TABLE[n] : (int) formula(n);
    }

    /** Highest level fully reached with {@code total} experience points. */
    public static int levelFor(int total) {
        int n = 0;
        while (totalForLevel(n + 1) <= total) {
            n++;
        }
        return n;
    }

    /** Progress (0-1) from the current level toward the next. */
    public static float progress(int total) {
        int level = levelFor(total);
        int base = totalForLevel(level);
        int next = totalForLevel(level + 1);
        if (next <= base) {
            return 0f;
        }
        return (float) (total - base) / (next - base);
    }
}
