package com.minecraft.entity;

import com.minecraft.entity.mob.Creeper;
import com.minecraft.entity.mob.Pig;
import com.minecraft.entity.mob.Zombie;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MobTest {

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
    void zombieAttacksAdjacentPlayer() {
        World world = worldWithFloor(10, 8);
        world.setTime(18000); // midnight: no daylight burn interference
        Player player = new Player(world);
        player.setPosition(0.5, 11, 0.5);
        Zombie zombie = new Zombie(world, 1.6, 11, 0.5);
        world.spawnMob(zombie);

        for (int i = 0; i < 30; i++) {
            world.tickEntities(player);
        }
        assertTrue(player.health < 20, "adjacent zombie should land hits");
    }

    @Test
    void zombieBurnsInDaylight() {
        World world = worldWithFloor(10, 8);
        world.setTime(6000); // noon
        Player player = new Player(world);
        player.setPosition(40, 11, 40); // far away: zombie just wanders
        Zombie zombie = new Zombie(world, 0.5, 11, 0.5);
        world.spawnMob(zombie);

        for (int i = 0; i < 45; i++) {
            zombie.tick(player);
        }
        assertTrue(zombie.health < 20, "exposed zombie burns at noon");
    }

    @Test
    void deadMobPlaysOutDeathAnimationThenVanishes() {
        World world = worldWithFloor(10, 8);
        Player player = new Player(world);
        player.setPosition(40, 11, 40);
        Pig pig = new Pig(world, 0.5, 11, 0.5);
        world.spawnMob(pig);

        pig.hurt(50);
        assertEquals(0, pig.health);
        for (int i = 0; i < 19; i++) {
            world.tickEntities(player);
        }
        assertEquals(1, world.mobs().size(), "corpse lingers for the animation");
        world.tickEntities(player);
        assertEquals(0, world.mobs().size(), "removed after 20 ticks");
    }

    @Test
    void creeperFusesAndExplodes() {
        World world = worldWithFloor(10, 8);
        world.setTime(18000);
        Player player = new Player(world);
        player.setPosition(0.5, 11, 0.5);
        Creeper creeper = new Creeper(world, 2.0, 11, 0.5);
        world.spawnMob(creeper);

        for (int i = 0; i < 60 && !world.mobs().isEmpty(); i++) {
            world.tickEntities(player);
        }
        assertTrue(world.mobs().isEmpty(), "creeper removes itself when exploding");
        assertTrue(player.health < 20, "explosion damages the nearby player");
        assertEquals(BlockRegistry.AIR, world.getBlockId(1, 10, 0),
                "explosion clears floor blocks near the blast");
    }

    @Test
    void explosionSparesBedrockAndDistantBlocks() {
        World world = worldWithFloor(10, 8);
        world.setBlock(1, 11, 0, BlockRegistry.BEDROCK);
        Player player = new Player(world);
        player.setPosition(40, 11, 40);
        Creeper source = new Creeper(world, 0.5, 11.5, 0.5);

        world.explode(source, 0.5, 11.5, 0.5, 3.0f, player);
        assertEquals(BlockRegistry.BEDROCK, world.getBlockId(1, 11, 0));
        assertEquals(BlockRegistry.STONE, world.getBlockId(7, 10, 0),
                "blocks beyond the blast radius survive");
        assertEquals(20, player.health, "player far away takes no damage");
    }

    @Test
    void pigPanicsAwayFromAttacker() {
        World world = worldWithFloor(10, 16);
        Player player = new Player(world);
        player.setPosition(40, 11, 40);
        Pig pig = new Pig(world, 0.5, 11, 0.5);
        world.spawnMob(pig);

        pig.hurt(2, pig.x - 1, pig.z); // hit from -X: should flee toward +X
        double startX = pig.x;
        for (int i = 0; i < 30; i++) {
            world.tickEntities(player);
        }
        assertTrue(pig.x > startX + 1, "panicking pig runs away from the hit");
    }
}
