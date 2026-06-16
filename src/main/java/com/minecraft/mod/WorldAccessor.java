package com.minecraft.mod;

import com.minecraft.world.World;

/**
 * A thin, mod-safe view of the live world handed to gameplay events. Wraps the
 * game {@link World}; null during {@link ModEntry#onLoad} (no world exists yet).
 */
public interface WorldAccessor {

    int getBlock(int x, int y, int z);

    void setBlock(int x, int y, int z, int id);

    /** Display name of the block id at the position. */
    String blockName(int x, int y, int z);

    /** Highest solid surface y at the given column, for safe placement. */
    int surfaceY(int x, int z);

    /** World time in ticks since start (24000 ticks per day). */
    long timeOfDay();

    boolean isRaining();

    /** The underlying game world, for advanced mods that need full access. */
    World raw();
}
