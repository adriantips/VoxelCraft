package com.minecraft.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortalTest {

    /** Builds a 2x3 obsidian frame in the X plane at z, interior x in [1,2]. */
    private static void buildFrame(World world, boolean complete) {
        for (int x = 0; x <= 3; x++) {
            for (int y = 64; y <= 68; y++) {
                world.setBlock(x, y, 0, BlockRegistry.AIR);
            }
        }
        for (int x = 0; x <= 3; x++) {
            world.setBlock(x, 64, 0, BlockRegistry.OBSIDIAN); // bottom
            if (complete || x != 2) {
                world.setBlock(x, 68, 0, BlockRegistry.OBSIDIAN); // top (gap if incomplete)
            }
        }
        for (int y = 65; y <= 67; y++) {
            world.setBlock(0, y, 0, BlockRegistry.OBSIDIAN);
            world.setBlock(3, y, 0, BlockRegistry.OBSIDIAN);
        }
    }

    @Test
    void igniteFillsACompleteFrame() {
        World world = new World(0L);
        buildFrame(world, true);
        assertTrue(Portal.ignite(world, 1, 66, 0));
        for (int x = 1; x <= 2; x++) {
            for (int y = 65; y <= 67; y++) {
                assertEquals(BlockRegistry.NETHER_PORTAL, world.getBlockId(x, y, 0),
                        "portal missing at " + x + "," + y);
            }
        }
    }

    @Test
    void igniteRejectsAnOpenFrame() {
        World world = new World(0L);
        buildFrame(world, false);
        assertFalse(Portal.ignite(world, 1, 66, 0));
        assertEquals(BlockRegistry.AIR, world.getBlockId(1, 66, 0));
    }

    @Test
    void buildDestinationMakesAStandablePortal() {
        World world = new World(0L, Dimension.NETHER);
        int[] spawn = Portal.buildDestination(world, 0, 64, 0);
        assertEquals(0, spawn[0]);
        assertEquals(64, spawn[1]);
        // Portal block at the feet, solid obsidian platform underneath.
        assertEquals(BlockRegistry.NETHER_PORTAL, world.getBlockId(spawn[0], spawn[1], spawn[2]));
        assertEquals(BlockRegistry.OBSIDIAN, world.getBlockId(spawn[0], spawn[1] - 1, spawn[2]));
    }
}
