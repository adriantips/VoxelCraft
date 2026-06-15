package com.minecraft.item;

import com.minecraft.world.BlockRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SmeltingTest {

    @Test
    void oreAndBlockRecipes() {
        assertEquals(ItemRegistry.IRON_INGOT, Smelting.result(BlockRegistry.IRON_ORE));
        assertEquals(ItemRegistry.GOLD_INGOT, Smelting.result(BlockRegistry.GOLD_ORE));
        assertEquals(BlockRegistry.GLASS, Smelting.result(BlockRegistry.SAND));
        assertEquals(BlockRegistry.STONE, Smelting.result(BlockRegistry.COBBLESTONE));
    }

    @Test
    void nonSmeltablesHaveNoResult() {
        assertEquals(0, Smelting.result(BlockRegistry.DIRT));
        assertEquals(0, Smelting.result(ItemRegistry.COAL));
        assertEquals(0, Smelting.result(0));
    }

    @Test
    void fuelBurnTimes() {
        assertEquals(1600, Smelting.fuelTicks(ItemRegistry.COAL));
        assertEquals(300, Smelting.fuelTicks(BlockRegistry.PLANKS));
        assertEquals(300, Smelting.fuelTicks(BlockRegistry.LOG));
        assertEquals(100, Smelting.fuelTicks(ItemRegistry.STICK));
        assertEquals(200, Smelting.fuelTicks(ItemRegistry.WOODEN_PICKAXE));
        assertEquals(0, Smelting.fuelTicks(BlockRegistry.STONE));
        assertEquals(0, Smelting.fuelTicks(ItemRegistry.IRON_INGOT));
    }
}
