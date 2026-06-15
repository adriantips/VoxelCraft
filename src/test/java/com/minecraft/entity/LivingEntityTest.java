package com.minecraft.entity;

import com.minecraft.world.BlockRegistry;
import com.minecraft.world.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LivingEntityTest {

    private World worldWithFloor(int floorY, int radius) {
        World world = new World(0L);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                world.setBlock(x, floorY, z, BlockRegistry.STONE);
            }
        }
        return world;
    }

    @Test
    void hurtReducesHealthAndGrantsInvulnerability() {
        World world = worldWithFloor(10, 4);
        Player player = new Player(world);
        player.setPosition(0.5, 11, 0.5);

        assertTrue(player.hurt(4));
        assertEquals(16, player.health);
        assertFalse(player.hurt(4), "second hit during invulnerability is ignored");
        assertEquals(16, player.health);

        for (int i = 0; i < 11; i++) {
            player.tick(0, 0, false, false, false);
        }
        assertTrue(player.hurt(4));
        assertEquals(12, player.health);
    }

    @Test
    void knockbackPushesAwayFromAttacker() {
        World world = worldWithFloor(10, 4);
        Player player = new Player(world);
        player.setPosition(0.5, 11, 0.5);
        player.hurt(1, player.x - 1, player.z);
        assertTrue(player.velX > 0, "pushed away from an attacker to the -X side");
        assertTrue(player.velY > 0, "knockback pops the target up");
    }

    @Test
    void fallDamageScalesWithDistance() {
        World world = worldWithFloor(10, 4);
        Player player = new Player(world);
        player.setPosition(0.5, 21, 0.5); // 10-block drop

        for (int i = 0; i < 80 && !player.onGround; i++) {
            player.tick(0, 0, false, false, false);
        }
        assertTrue(player.onGround);
        assertEquals(20 - 7, player.health, "10 block fall deals floor(10-3) damage");
    }

    @Test
    void shortFallIsHarmless() {
        World world = worldWithFloor(10, 4);
        Player player = new Player(world);
        player.setPosition(0.5, 13.5, 0.5);
        for (int i = 0; i < 40 && !player.onGround; i++) {
            player.tick(0, 0, false, false, false);
        }
        assertEquals(20, player.health);
    }

    @Test
    void deathClampsHealthAtZero() {
        World world = worldWithFloor(10, 4);
        Player player = new Player(world);
        player.setPosition(0.5, 11, 0.5);
        player.hurt(50);
        assertEquals(0, player.health);
        player.revive();
        assertEquals(20, player.health);
    }
}
