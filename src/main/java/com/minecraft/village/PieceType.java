package com.minecraft.village;

/**
 * The kinds of building a village is assembled from, each with a fixed
 * footprint (width along X, depth along Z) and the random-placement weight used
 * when seeding pieces along a path arm.
 */
public enum PieceType {
    WELL(4, 4, 0),
    HOUSE_SMALL(7, 9, 40),
    HOUSE_LARGE(9, 12, 10),
    FARM(9, 9, 20),
    BLACKSMITH(8, 10, 5),
    LIBRARY(7, 9, 5),
    CHURCH(6, 6, 5);

    public final int width;
    public final int depth;
    /** Selection weight along a path arm (WELL is placed manually, weight 0). */
    public final int weight;

    PieceType(int width, int depth, int weight) {
        this.width = width;
        this.depth = depth;
        this.weight = weight;
    }
}
