package com.minecraft.entity;

import com.minecraft.entity.mob.IronGolem;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The T-shape detection that turns iron blocks + a pumpkin into a golem. */
class IronGolemBuildTest {

    private static final int IRON = BlockRegistry.IRON_BLOCK;
    private static final int PUMPKIN = BlockRegistry.PUMPKIN;

    @Test
    void validEastWestShapeSpawnsGolemAndClearsBlocks() {
        World world = new World(1L);
        int x = 10;
        int py = 66;
        int z = 10;
        // East-west arms.
        world.setBlock(x, py, z, PUMPKIN);
        world.setBlock(x, py - 1, z, IRON);
        world.setBlock(x, py - 2, z, IRON);
        world.setBlock(x + 1, py - 1, z, IRON);
        world.setBlock(x - 1, py - 1, z, IRON);

        IronGolem golem = IronGolem.tryBuild(world, x, py, z);
        assertNotNull(golem);
        assertEquals(100, golem.health);
        // The five structure blocks are consumed.
        assertEquals(BlockRegistry.AIR, world.getBlockId(x, py, z));
        assertEquals(BlockRegistry.AIR, world.getBlockId(x, py - 1, z));
        assertEquals(BlockRegistry.AIR, world.getBlockId(x, py - 2, z));
        assertEquals(BlockRegistry.AIR, world.getBlockId(x + 1, py - 1, z));
        assertEquals(BlockRegistry.AIR, world.getBlockId(x - 1, py - 1, z));
    }

    @Test
    void northSouthShapeAlsoWorks() {
        World world = new World(2L);
        int x = 5;
        int py = 70;
        int z = 5;
        world.setBlock(x, py, z, PUMPKIN);
        world.setBlock(x, py - 1, z, IRON);
        world.setBlock(x, py - 2, z, IRON);
        world.setBlock(x, py - 1, z + 1, IRON);
        world.setBlock(x, py - 1, z - 1, IRON);
        assertNotNull(IronGolem.tryBuild(world, x, py, z));
    }

    @Test
    void incompleteShapeDoesNotBuild() {
        World world = new World(3L);
        int x = 0;
        int py = 64;
        int z = 0;
        // Missing one arm.
        world.setBlock(x, py, z, PUMPKIN);
        world.setBlock(x, py - 1, z, IRON);
        world.setBlock(x, py - 2, z, IRON);
        world.setBlock(x + 1, py - 1, z, IRON);
        assertNull(IronGolem.tryBuild(world, x, py, z));
        // Blocks are untouched.
        assertEquals(IRON, world.getBlockId(x, py - 1, z));
    }

    @Test
    void playerBuiltGolemIsNeutral() {
        World world = new World(4L);
        IronGolem golem = new IronGolem(world, 0, 64, 0, true);
        assertEquals(true, golem.playerBuilt);
    }
}
