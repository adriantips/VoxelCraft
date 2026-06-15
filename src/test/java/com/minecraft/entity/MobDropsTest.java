package com.minecraft.entity;

import com.minecraft.entity.mob.Chicken;
import com.minecraft.entity.mob.Cow;
import com.minecraft.entity.mob.Pig;
import com.minecraft.entity.mob.Sheep;
import com.minecraft.entity.mob.Zombie;
import com.minecraft.item.ItemRegistry;
import com.minecraft.world.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Food/material loot tables for the killable mobs. */
class MobDropsTest {

    private final World world = new World(0L);

    private int countOf(int[][] loot, int id) {
        for (int[] drop : loot) {
            if (drop[0] == id) {
                return drop[1];
            }
        }
        return -1;
    }

    @Test
    void cowDropsBeefAndLeather() {
        int[][] loot = new Cow(world, 0, 0, 0).dropLoot();
        assertTrue(countOf(loot, ItemRegistry.RAW_BEEF) >= 1);
        assertTrue(countOf(loot, ItemRegistry.LEATHER) >= 0);
    }

    @Test
    void pigDropsPorkchop() {
        int[][] loot = new Pig(world, 0, 0, 0).dropLoot();
        assertTrue(countOf(loot, ItemRegistry.RAW_PORKCHOP) >= 1);
    }

    @Test
    void chickenDropsChickenAndFeather() {
        int[][] loot = new Chicken(world, 0, 0, 0).dropLoot();
        assertEquals(1, countOf(loot, ItemRegistry.RAW_CHICKEN));
        assertTrue(countOf(loot, ItemRegistry.FEATHER) >= 0);
    }

    @Test
    void unshearedSheepDropsMuttonAndWool() {
        int[][] loot = new Sheep(world, 0, 0, 0).dropLoot();
        assertTrue(countOf(loot, ItemRegistry.RAW_MUTTON) >= 1);
        assertEquals(1, countOf(loot, com.minecraft.world.BlockRegistry.WOOL));
    }

    @Test
    void zombieDropsRottenFleshEntry() {
        int[][] loot = new Zombie(world, 0, 0, 0).dropLoot();
        assertTrue(countOf(loot, ItemRegistry.ROTTEN_FLESH) >= 0);
    }
}
