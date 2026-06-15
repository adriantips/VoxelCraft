package com.minecraft.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LightEngineTest {

    private static World freshChunk() {
        World world = new World(0L);
        world.ensureChunksAround(8, 8, 0, Integer.MAX_VALUE);
        return world;
    }

    @Test
    void openColumnIsFullSkyAndSurfaceIsShadowed() {
        World world = freshChunk();
        int top = world.topSolidY(8, 8);
        assertTrue(top > 0);
        // The opaque surface block blocks the sky; open air above is full.
        assertEquals(15, world.getSkyLight(8, top + 1, 8));
        assertEquals(15, world.getSkyLight(8, top + 40, 8));
        assertEquals(0, world.getSkyLight(8, top, 8));
        // Solid ground a few blocks down stays dark.
        assertEquals(0, world.getSkyLight(8, top - 3, 8));
    }

    @Test
    void blockLightRadiatesAndAttenuatesByOnePerBlock() {
        World world = freshChunk();
        // Well above terrain: a pocket of open air.
        int y = 140;
        world.setBlock(8, y, 8, BlockRegistry.GLOWSTONE);

        assertEquals(15, world.getBlockLight(8, y, 8));
        assertEquals(14, world.getBlockLight(9, y, 8));
        assertEquals(14, world.getBlockLight(8, y + 1, 8));
        assertEquals(13, world.getBlockLight(10, y, 8));
        assertEquals(10, world.getBlockLight(13, y, 8));
        // Diagonal is Manhattan distance 2 -> 13.
        assertEquals(13, world.getBlockLight(9, y + 1, 8));
    }

    @Test
    void blockLightClearsWhenSourceIsRemoved() {
        World world = freshChunk();
        int y = 140;
        world.setBlock(8, y, 8, BlockRegistry.GLOWSTONE);
        assertEquals(14, world.getBlockLight(9, y, 8));

        world.setBlock(8, y, 8, BlockRegistry.AIR);
        assertEquals(0, world.getBlockLight(8, y, 8));
        assertEquals(0, world.getBlockLight(9, y, 8));
        assertEquals(0, world.getBlockLight(13, y, 8));
    }

    @Test
    void opaqueBlockBlocksBlockLight() {
        World world = freshChunk();
        int y = 140;
        world.setBlock(8, y, 8, BlockRegistry.GLOWSTONE);
        // A solid wall two blocks east shadows everything directly behind it.
        world.setBlock(10, y, 8, BlockRegistry.STONE);
        // The wall cell holds no light and the far side is dimmer than open air.
        assertEquals(0, world.getBlockLight(10, y, 8));
        assertTrue(world.getBlockLight(11, y, 8) < world.getBlockLight(9, y, 8));
    }

    @Test
    void breakingSurfaceLetsSkyLightFloorBelow() {
        World world = freshChunk();
        int top = world.topSolidY(8, 8);
        // Carve the top block away; the newly exposed block sees full sky.
        world.setBlock(8, top, 8, BlockRegistry.AIR);
        assertEquals(15, world.getSkyLight(8, top, 8));
    }
}
