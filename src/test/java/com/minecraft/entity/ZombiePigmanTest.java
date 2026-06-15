package com.minecraft.entity;

import com.minecraft.entity.mob.ZombiePigman;
import com.minecraft.world.Dimension;
import com.minecraft.world.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZombiePigmanTest {

    @Test
    void pigmanIsNeutralUntilStruck() {
        World world = new World(0L, Dimension.NETHER);
        ZombiePigman pigman = new ZombiePigman(world, 8.5, 64, 8.5);
        assertFalse(pigman.isAngered());
        assertFalse(pigman.hostile(), "pigman is neutral, not a capped hostile");

        boolean applied = pigman.hurt(3, 0, 0);
        assertTrue(applied);
        assertTrue(pigman.isAngered(), "a struck pigman turns hostile");
    }
}
