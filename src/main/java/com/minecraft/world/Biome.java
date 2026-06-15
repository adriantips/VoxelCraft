package com.minecraft.world;

/**
 * Coarse overworld biome used for surface decoration and village placement.
 * Derived from height and a low-frequency temperature noise rather than a full
 * biome map, which is enough to gate where (and in what style) villages spawn.
 */
public enum Biome {
    OCEAN,
    PLAINS,
    FOREST,
    DESERT,
    SAVANNA,
    TAIGA,
    SNOWY,
    MOUNTAINS;

    /** Biomes in which a village may generate. */
    public boolean allowsVillages() {
        return this == PLAINS || this == DESERT || this == SAVANNA
                || this == TAIGA || this == SNOWY;
    }
}
