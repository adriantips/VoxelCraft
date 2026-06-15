package com.minecraft.entity;

import com.minecraft.world.BlockRegistry;
import com.minecraft.world.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerPhysicsTest {

    private World worldWithFloor(int floorY) {
        World world = new World(0L);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                world.setBlock(x, floorY, z, BlockRegistry.STONE);
            }
        }
        return world;
    }

    @Test
    void playerFallsAndLandsOnFloor() {
        World world = worldWithFloor(10);
        Player player = new Player(world);
        player.setPosition(0.5, 20, 0.5);
        for (int i = 0; i < 60; i++) {
            player.tick(0, 0, false, false, false);
        }
        assertEquals(11.0, player.y, 1e-6, "player should rest on top of the floor");
        assertTrue(player.onGround);
        // Gravity reapplies after the move, so resting velY is one tick of gravity.
        assertEquals(-0.0784, player.velY, 1e-4);
    }

    @Test
    void wallStopsHorizontalMotion() {
        World world = worldWithFloor(10);
        for (int y = 11; y <= 13; y++) {
            world.setBlock(2, y, 0, BlockRegistry.STONE);
        }
        Player player = new Player(world);
        player.setPosition(0.5, 11, 0.5);
        player.yaw = (float) (Math.PI / 2); // face +X
        for (int i = 0; i < 40; i++) {
            player.tick(1, 0, false, false, false);
        }
        assertTrue(player.x <= 2.0 - Player.WIDTH / 2 + 1e-6,
                "player should be stopped by the wall, x=" + player.x);
        assertFalse(player.x > 2.0, "player must not pass through the wall");
    }

    @Test
    void jumpLeavesGroundAndReturns() {
        World world = worldWithFloor(10);
        Player player = new Player(world);
        player.setPosition(0.5, 11, 0.5);
        for (int i = 0; i < 10; i++) {
            player.tick(0, 0, false, false, false);
        }
        assertTrue(player.onGround);

        player.tick(0, 0, true, false, false);
        assertFalse(player.onGround);
        assertTrue(player.y > 11.0);

        double peak = player.y;
        for (int i = 0; i < 40; i++) {
            player.tick(0, 0, false, false, false);
            peak = Math.max(peak, player.y);
        }
        assertTrue(peak > 12.0 && peak < 12.6, "jump apex should be ~1.25 blocks, got " + (peak - 11.0));
        assertEquals(11.0, player.y, 1e-6);
        assertTrue(player.onGround);
    }
}
