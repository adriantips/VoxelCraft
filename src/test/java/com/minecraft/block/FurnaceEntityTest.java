package com.minecraft.block;

import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.item.Smelting;
import com.minecraft.world.BlockRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FurnaceEntityTest {

    private static FurnaceEntity furnace(int inputId, int inputCount, int fuelId, int fuelCount) {
        FurnaceEntity furnace = new FurnaceEntity();
        if (inputId != 0) {
            furnace.input = new ItemStack(inputId, inputCount);
        }
        if (fuelId != 0) {
            furnace.fuel = new ItemStack(fuelId, fuelCount);
        }
        return furnace;
    }

    @Test
    void coalLightsTheFurnaceAndIsConsumed() {
        FurnaceEntity f = furnace(BlockRegistry.IRON_ORE, 1, ItemRegistry.COAL, 2);
        assertTrue(f.tick(), "lighting must report a lit-state change");
        assertTrue(f.burning());
        assertEquals(1600, f.fuelTotal);
        assertEquals(1, f.fuel.count());
    }

    @Test
    void smeltsOneItemAfterTwoHundredTicks() {
        FurnaceEntity f = furnace(BlockRegistry.IRON_ORE, 2, ItemRegistry.COAL, 1);
        for (int i = 0; i < Smelting.SMELT_TICKS; i++) {
            f.tick();
        }
        assertEquals(ItemRegistry.IRON_INGOT, f.output.id());
        assertEquals(1, f.output.count());
        assertEquals(1, f.input.count());
        assertEquals(0, f.cookTime);
    }

    @Test
    void noFuelMeansNoSmelting() {
        FurnaceEntity f = furnace(BlockRegistry.IRON_ORE, 1, 0, 0);
        for (int i = 0; i < 300; i++) {
            assertFalse(f.tick());
        }
        assertFalse(f.burning());
        assertTrue(f.output.isEmpty());
        assertEquals(0, f.cookTime);
    }

    @Test
    void nonSmeltableInputNeverIgnitesFuel() {
        FurnaceEntity f = furnace(BlockRegistry.DIRT, 1, ItemRegistry.COAL, 1);
        for (int i = 0; i < 300; i++) {
            f.tick();
        }
        assertFalse(f.burning());
        assertEquals(1, f.fuel.count());
    }

    @Test
    void fullOutputBlocksSmeltingAndFuelUse() {
        FurnaceEntity f = furnace(BlockRegistry.SAND, 1, ItemRegistry.COAL, 1);
        f.output = new ItemStack(BlockRegistry.GLASS, 64);
        for (int i = 0; i < 300; i++) {
            f.tick();
        }
        assertFalse(f.burning());
        assertEquals(1, f.fuel.count());
        assertEquals(64, f.output.count());
        assertEquals(1, f.input.count());
    }

    @Test
    void mismatchedOutputBlocksSmelting() {
        FurnaceEntity f = furnace(BlockRegistry.SAND, 1, ItemRegistry.COAL, 1);
        f.output = new ItemStack(ItemRegistry.IRON_INGOT, 1);
        for (int i = 0; i < 300; i++) {
            f.tick();
        }
        assertEquals(1, f.output.count());
        assertEquals(ItemRegistry.IRON_INGOT, f.output.id());
        assertEquals(1, f.input.count());
    }

    @Test
    void fireKeepsBurningAfterInputRunsOutThenDies() {
        FurnaceEntity f = furnace(BlockRegistry.SAND, 1, BlockRegistry.PLANKS, 1);
        // Planks burn 300 ticks; the single sand finishes at tick 200.
        for (int i = 0; i < Smelting.SMELT_TICKS; i++) {
            f.tick();
        }
        assertEquals(BlockRegistry.GLASS, f.output.id());
        assertTrue(f.input.isEmpty());
        assertTrue(f.burning(), "leftover fuel keeps burning with nothing to smelt");

        boolean changed = false;
        for (int i = 0; i < 150; i++) {
            changed |= f.tick();
        }
        assertTrue(changed, "fire must go out and report the change");
        assertFalse(f.burning());
    }

    @Test
    void removingInputResetsCookProgress() {
        FurnaceEntity f = furnace(BlockRegistry.IRON_ORE, 1, ItemRegistry.COAL, 1);
        for (int i = 0; i < 100; i++) {
            f.tick();
        }
        assertTrue(f.cookTime > 0);
        f.input = ItemStack.empty();
        f.tick();
        assertEquals(0, f.cookTime);
    }

    @Test
    void coalSmeltsEightItems() {
        FurnaceEntity f = furnace(BlockRegistry.COBBLESTONE, 10, ItemRegistry.COAL, 1);
        for (int i = 0; i < 1601; i++) {
            f.tick();
        }
        assertFalse(f.burning());
        assertEquals(BlockRegistry.STONE, f.output.id());
        assertEquals(8, f.output.count());
        assertEquals(2, f.input.count());
    }
}
