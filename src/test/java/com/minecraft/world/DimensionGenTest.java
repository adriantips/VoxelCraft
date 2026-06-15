package com.minecraft.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DimensionGenTest {

    @Test
    void netherIsDeterministicForSameSeed() {
        NetherGenerator a = new NetherGenerator(7L);
        NetherGenerator b = new NetherGenerator(7L);
        Chunk ca = new Chunk(1, -3);
        Chunk cb = new Chunk(1, -3);
        a.generate(ca);
        b.generate(cb);
        for (int x = 0; x < Chunk.WIDTH; x++) {
            for (int y = 0; y <= NetherGenerator.CEILING; y++) {
                for (int z = 0; z < Chunk.WIDTH; z++) {
                    assertEquals(ca.getBlockId(x, y, z), cb.getBlockId(x, y, z),
                            "mismatch at " + x + "," + y + "," + z);
                }
            }
        }
    }

    @Test
    void netherHasBedrockShellAndNoSkyLight() {
        World world = new World(7L, Dimension.NETHER);
        world.ensureChunksAround(8, 8, 0, Integer.MAX_VALUE);
        for (int x = 0; x < Chunk.WIDTH; x++) {
            for (int z = 0; z < Chunk.WIDTH; z++) {
                assertEquals(BlockRegistry.BEDROCK, world.getBlockId(x, 0, z));
                assertEquals(BlockRegistry.BEDROCK, world.getBlockId(x, NetherGenerator.CEILING, z));
            }
        }
        // The bedrock ceiling blocks all sky light below it.
        assertEquals(0, world.getSkyLight(8, 64, 8));
    }

    @Test
    void endHasACentralIslandSurroundedByVoid() {
        World world = new World(7L, Dimension.END);
        world.ensureChunksAround(0, 0, 2, Integer.MAX_VALUE);
        assertTrue(world.topSolidY(0, 0) > 0, "island should exist at the origin");
        // Far out is empty void.
        assertFalse(world.topSolidY(400, 400) > 0, "the void should be empty far from centre");
    }
}
