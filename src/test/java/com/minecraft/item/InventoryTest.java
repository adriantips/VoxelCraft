package com.minecraft.item;

import com.minecraft.world.BlockRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventoryTest {

    @Test
    void addMergesIntoExistingStackBeforeEmptySlot() {
        Inventory inv = new Inventory();
        inv.set(20, new ItemStack(BlockRegistry.STONE, 30));
        int leftover = inv.add(BlockRegistry.STONE, 10);
        assertEquals(0, leftover);
        assertEquals(40, inv.get(20).count());
        assertTrue(inv.get(0).isEmpty());
    }

    @Test
    void addFillsHotbarSlotZeroFirstWhenAllEmpty() {
        Inventory inv = new Inventory();
        int leftover = inv.add(BlockRegistry.DIRT, 5);
        assertEquals(0, leftover);
        assertEquals(BlockRegistry.DIRT, inv.get(0).id());
        assertEquals(5, inv.get(0).count());
        assertTrue(inv.get(1).isEmpty());
    }

    @Test
    void addSpansMultipleStacks() {
        Inventory inv = new Inventory();
        int leftover = inv.add(BlockRegistry.COBBLESTONE, 100);
        assertEquals(0, leftover);
        assertEquals(64, inv.get(0).count());
        assertEquals(36, inv.get(1).count());
        assertEquals(BlockRegistry.COBBLESTONE, inv.get(1).id());
        assertTrue(inv.get(2).isEmpty());
    }

    @Test
    void addMergesIntoPartialStackThenOverflowsToEmptySlot() {
        Inventory inv = new Inventory();
        inv.set(20, new ItemStack(BlockRegistry.SAND, 60));
        int leftover = inv.add(BlockRegistry.SAND, 10);
        assertEquals(0, leftover);
        assertEquals(64, inv.get(20).count());
        assertEquals(6, inv.get(0).count());
        assertEquals(BlockRegistry.SAND, inv.get(0).id());
    }

    @Test
    void addReturnsLeftoverWhenInventoryFull() {
        Inventory inv = new Inventory();
        for (int i = 0; i < Inventory.SIZE; i++) {
            inv.set(i, new ItemStack(BlockRegistry.STONE, ItemStack.MAX_STACK));
        }
        assertEquals(10, inv.add(BlockRegistry.STONE, 10));
        assertEquals(7, inv.add(BlockRegistry.DIRT, 7));
    }

    @Test
    void addIgnoresAirAndNonPositiveCounts() {
        Inventory inv = new Inventory();
        assertEquals(0, inv.add(BlockRegistry.AIR, 10));
        assertEquals(0, inv.add(BlockRegistry.STONE, 0));
        assertEquals(0, inv.add(BlockRegistry.STONE, -3));
        for (int i = 0; i < Inventory.SIZE; i++) {
            assertTrue(inv.get(i).isEmpty());
        }
    }

    @Test
    void consumeOneDecrementsAndEmptiesAtZero() {
        Inventory inv = new Inventory();
        inv.set(4, new ItemStack(BlockRegistry.PLANKS, 2));
        assertTrue(inv.consumeOne(4));
        assertEquals(1, inv.get(4).count());
        assertTrue(inv.consumeOne(4));
        assertTrue(inv.get(4).isEmpty());
        assertFalse(inv.consumeOne(4));
        assertFalse(inv.consumeOne(0));
    }

    @Test
    void setNormalizesNullToEmpty() {
        Inventory inv = new Inventory();
        inv.set(3, null);
        assertTrue(inv.get(3).isEmpty());
        assertEquals(0, inv.get(3).count());
    }

    @Test
    void splitTakesAtMostAvailableCount() {
        ItemStack stack = new ItemStack(BlockRegistry.GRAVEL, 5);
        ItemStack taken = stack.split(10);
        assertEquals(5, taken.count());
        assertEquals(BlockRegistry.GRAVEL, taken.id());
        assertTrue(stack.isEmpty());

        ItemStack half = new ItemStack(BlockRegistry.GRAVEL, 8).split(3);
        assertEquals(3, half.count());
    }

    @Test
    void growStopsAtMaxStackAndReturnsLeftover() {
        ItemStack stack = new ItemStack(BlockRegistry.STONE, 60);
        assertEquals(6, stack.grow(10));
        assertEquals(ItemStack.MAX_STACK, stack.count());
        assertEquals(0, stack.grow(0));
        assertEquals(0, new ItemStack(BlockRegistry.STONE, 1).grow(63));
    }

    @Test
    void shrinkClampsAtZero() {
        ItemStack stack = new ItemStack(BlockRegistry.DIRT, 3);
        stack.shrink(10);
        assertEquals(0, stack.count());
        assertTrue(stack.isEmpty());
    }

    @Test
    void canStackWithRequiresSameIdAndBothNonEmpty() {
        ItemStack stone = new ItemStack(BlockRegistry.STONE, 1);
        assertTrue(stone.canStackWith(new ItemStack(BlockRegistry.STONE, 5)));
        assertFalse(stone.canStackWith(new ItemStack(BlockRegistry.DIRT, 5)));
        assertFalse(stone.canStackWith(ItemStack.empty()));
        assertFalse(ItemStack.empty().canStackWith(stone));
        assertFalse(stone.canStackWith(new ItemStack(BlockRegistry.STONE, 0)));
    }

    @Test
    void copyIsIndependent() {
        ItemStack stack = new ItemStack(BlockRegistry.LOG, 7);
        ItemStack copy = stack.copy();
        copy.shrink(7);
        assertEquals(7, stack.count());
        assertTrue(copy.isEmpty());
    }
}

