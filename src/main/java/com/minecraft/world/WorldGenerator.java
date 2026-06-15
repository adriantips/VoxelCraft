package com.minecraft.world;

import com.minecraft.village.Village;

/** Fills a freshly created chunk with terrain for one dimension. */
public interface WorldGenerator {
    void generate(Chunk chunk);

    /**
     * The village whose centre chunk is exactly this chunk, or null. Used by the
     * world to spawn villagers/golem once, when the centre first generates.
     * Dimensions without villages keep the default (none).
     */
    default Village villageCenteredAt(int chunkX, int chunkZ) {
        return null;
    }

    /** The pillager outpost centred on this chunk, or null. */
    default com.minecraft.village.Outpost outpostCenteredAt(int chunkX, int chunkZ) {
        return null;
    }
}
