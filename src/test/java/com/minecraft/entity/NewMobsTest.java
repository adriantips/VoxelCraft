package com.minecraft.entity;

import com.minecraft.entity.mob.Chicken;
import com.minecraft.entity.mob.Sheep;
import com.minecraft.entity.mob.Slime;
import com.minecraft.entity.mob.Spider;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NewMobsTest {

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
    void slimeSplitsIntoSmallerSlimesOnDeath() {
        World world = worldWithFloor(10, 8);
        Player player = new Player(world);
        player.setPosition(40, 11, 40);
        Slime big = new Slime(world, 2, 0.5, 11, 0.5);
        world.spawnMob(big);

        big.hurt(100); // size 2 has 4 health
        assertEquals(0, big.health);

        world.tickEntities(player); // flushes the queued children
        long children = world.mobs().stream()
                .filter(m -> m instanceof Slime s && s.size == 1)
                .count();
        assertTrue(children >= 2, "a medium slime splits into at least two small ones");
    }

    @Test
    void smallSlimeDoesNotSplit() {
        World world = worldWithFloor(10, 8);
        Player player = new Player(world);
        player.setPosition(40, 11, 40);
        Slime small = new Slime(world, 1, 0.5, 11, 0.5);
        world.spawnMob(small);

        small.hurt(100);
        world.tickEntities(player);
        assertEquals(1, world.mobs().size(), "small slime leaves only its own corpse");
    }

    @Test
    void spiderHuntsInDarkButNotInDaylight() {
        World dayWorld = worldWithFloor(10, 8);
        dayWorld.setTime(6000); // noon
        Player dayPlayer = new Player(dayWorld);
        dayPlayer.setPosition(0.5, 11, 0.5);
        Spider calmSpider = new Spider(dayWorld, 1.7, 11, 0.5);
        dayWorld.spawnMob(calmSpider);
        for (int i = 0; i < 40; i++) {
            dayWorld.tickEntities(dayPlayer);
        }
        assertEquals(20, dayPlayer.health, "spider stays neutral in bright daylight");

        World nightWorld = worldWithFloor(10, 8);
        nightWorld.setTime(18000); // midnight
        Player nightPlayer = new Player(nightWorld);
        nightPlayer.setPosition(0.5, 11, 0.5);
        Spider hunter = new Spider(nightWorld, 1.7, 11, 0.5);
        nightWorld.spawnMob(hunter);
        for (int i = 0; i < 40; i++) {
            nightWorld.tickEntities(nightPlayer);
        }
        assertTrue(nightPlayer.health < 20, "spider attacks in the dark");
    }

    @Test
    void shearedSheepRegrowsWoolByEatingGrass() {
        World world = worldWithFloor(10, 4);
        world.setBlock(0, 10, 0, BlockRegistry.GRASS);
        Sheep sheep = new Sheep(world, 0.5, 11, 0.5);

        assertFalse(sheep.sheared);
        assertTrue(sheep.shear() > 0, "shearing a woolly sheep yields wool");
        assertTrue(sheep.sheared);
        assertEquals(0, sheep.shear(), "a bare sheep yields nothing");

        assertTrue(sheep.tryEatGrass(), "sheep eats the grass underfoot");
        assertFalse(sheep.sheared, "eating grass regrows the coat");
        assertEquals(BlockRegistry.DIRT, world.getBlockId(0, 10, 0),
                "the eaten grass block turns to dirt");
    }

    @Test
    void chickenFlapsToBreakItsFall() {
        World world = new World(0L); // no floor: chicken falls freely
        Player player = new Player(world);
        player.setPosition(40, 11, 40);
        Chicken chicken = new Chicken(world, 0.5, 80, 0.5);
        world.spawnMob(chicken);

        for (int i = 0; i < 40; i++) {
            world.tickEntities(player);
        }
        assertTrue(chicken.velY >= -0.1001,
                "flapping caps fall speed near -0.1, well above free-fall terminal velocity");
        assertTrue(chicken.velY < 0, "chicken is still descending");
    }
}
