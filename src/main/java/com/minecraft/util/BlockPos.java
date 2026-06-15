package com.minecraft.util;

/** Immutable integer block coordinate. */
public record BlockPos(int x, int y, int z) {

    public double centerX() {
        return x + 0.5;
    }

    public double centerZ() {
        return z + 0.5;
    }

    public int distanceSq(int ox, int oy, int oz) {
        int dx = x - ox;
        int dy = y - oy;
        int dz = z - oz;
        return dx * dx + dy * dy + dz * dz;
    }
}
