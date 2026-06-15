package com.minecraft.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies {@link Portal#findGround} lands a destination portal on real ground
 * rather than floating at the source Y (the bug that dropped players high in
 * the Nether and killed them on the way down).
 */
class PortalGroundTest {

    @Test
    void findsTopmostStandableSurface() {
        World world = new World(0L);
        // Floor at y=40 with open air above; a high ledge that is not standable
        // because it has no air gap right above it.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                world.setBlock(dx, 40, dz, BlockRegistry.NETHERRACK);
            }
        }
        int feet = Portal.findGround(world, 0, 0, 118);
        assertEquals(41, feet, "feet should sit one block above the floor");
    }

    @Test
    void skipsLavaSurfaces() {
        World world = new World(0L);
        world.setBlock(0, 30, 0, BlockRegistry.NETHERRACK);
        world.setBlock(0, 31, 0, BlockRegistry.LAVA); // lava covers the rock
        // No air-topped solid exists, so no standable ground is reported.
        assertEquals(-1, Portal.findGround(world, 0, 0, 118));
    }

    @Test
    void returnsMinusOneForEmptyColumn() {
        World world = new World(0L);
        assertTrue(Portal.findGround(world, 5, 5, 118) < 0);
    }
}
