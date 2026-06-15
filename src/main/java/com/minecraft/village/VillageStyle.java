package com.minecraft.village;

import com.minecraft.world.Biome;
import com.minecraft.world.BlockRegistry;

/**
 * Block palette for a village, chosen from the centre biome. Plains and taiga
 * share a cobblestone/wood look (taiga leans on logs); desert is built from
 * sandstone with flat roofs.
 */
public enum VillageStyle {
    PLAINS(BlockRegistry.COBBLESTONE, BlockRegistry.COBBLESTONE, BlockRegistry.LOG,
            BlockRegistry.PLANKS, BlockRegistry.PLANKS, false),
    DESERT(BlockRegistry.SANDSTONE, BlockRegistry.SANDSTONE, BlockRegistry.SANDSTONE,
            BlockRegistry.SANDSTONE, BlockRegistry.SANDSTONE, true),
    TAIGA(BlockRegistry.COBBLESTONE, BlockRegistry.LOG, BlockRegistry.LOG,
            BlockRegistry.PLANKS, BlockRegistry.PLANKS, false);

    public final int foundation;
    public final int wall;
    public final int corner;
    public final int roof;
    public final int floor;
    /** Desert roofs are flat; others step inward to a pitch. */
    public final boolean flatRoof;

    VillageStyle(int foundation, int wall, int corner, int roof, int floor, boolean flatRoof) {
        this.foundation = foundation;
        this.wall = wall;
        this.corner = corner;
        this.roof = roof;
        this.floor = floor;
        this.flatRoof = flatRoof;
    }

    public static VillageStyle forBiome(Biome biome) {
        return switch (biome) {
            case DESERT -> DESERT;
            case TAIGA, SNOWY -> TAIGA;
            default -> PLAINS; // plains, savanna and any fallback
        };
    }
}
