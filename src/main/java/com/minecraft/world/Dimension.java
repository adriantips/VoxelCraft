package com.minecraft.world;

/**
 * The three worlds. Each carries its own lighting floor and fog so the
 * renderer can theme it: the Overworld has a real sky and day/night cycle,
 * the Nether is a sunless red cavern, the End a dim void island.
 */
public enum Dimension {
    OVERWORLD(true, 0.05f, 0.63f, 0.78f, 1.0f),
    NETHER(false, 0.13f, 0.20f, 0.03f, 0.03f),
    END(false, 0.10f, 0.06f, 0.03f, 0.10f);

    /** True if the dimension has open sky: day/night, sun/moon, sky light. */
    public final boolean hasSky;
    /** Lowest fraction of full brightness an unlit block can fall to. */
    public final float minLight;
    public final float fogR;
    public final float fogG;
    public final float fogB;

    Dimension(boolean hasSky, float minLight, float fogR, float fogG, float fogB) {
        this.hasSky = hasSky;
        this.minLight = minLight;
        this.fogR = fogR;
        this.fogG = fogG;
        this.fogB = fogB;
    }
}
