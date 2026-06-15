package com.minecraft.village;

import com.minecraft.world.Biome;

/**
 * Read-only terrain queries the village layout needs: surface height and biome
 * at any column. Both must be pure functions of the world seed so a village is
 * computed identically no matter which chunk triggers its generation.
 */
public interface TerrainSampler {
    int height(int x, int z);

    Biome biome(int x, int z);
}
