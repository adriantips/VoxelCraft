package com.minecraft.item;

import com.minecraft.world.BlockRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlotClicksTest {

    /** A plain array-backed container for exercising the engine. */
    private static final class Box implements SlotClicks.Container {
        final ItemStack[] slots;

        Box(int n) {
            slots = new ItemStack[n];
            for (int i = 0; i < n; i++) {
                slots[i] = ItemStack.empty();
            }
        }

        public int size() {
            return slots.length;
        }

        public ItemStack get(int index) {
            return slots[index];
        }

        public void set(int index, ItemStack stack) {
            slots[index] = stack == null ? ItemStack.empty() : stack;
        }
    }

    private static ItemStack stone(int n) {
        return new ItemStack(BlockRegistry.STONE, n);
    }

    @Test
    void leftClickPicksUpAndPlaces() {
        Box box = new Box(2);
        box.set(0, stone(10));
        ItemStack cursor = SlotClicks.pickup(box, 0, SlotClicks.LEFT, ItemStack.empty());
        assertEquals(10, cursor.count());
        assertTrue(box.get(0).isEmpty());

        cursor = SlotClicks.pickup(box, 1, SlotClicks.LEFT, cursor);
        assertTrue(cursor.isEmpty());
        assertEquals(10, box.get(1).count());
    }

    @Test
    void leftClickMergesWithLeftover() {
        Box box = new Box(1);
        box.set(0, stone(60));
        ItemStack cursor = SlotClicks.pickup(box, 0, SlotClicks.LEFT, stone(10));
        assertEquals(64, box.get(0).count(), "slot tops up to a full stack");
        assertEquals(6, cursor.count(), "the rest stays on the cursor");
    }

    @Test
    void leftClickSwapsDifferentItems() {
        Box box = new Box(1);
        box.set(0, stone(5));
        ItemStack cursor = SlotClicks.pickup(box, 0, SlotClicks.LEFT,
                new ItemStack(BlockRegistry.DIRT, 3));
        assertEquals(BlockRegistry.DIRT, box.get(0).id());
        assertEquals(BlockRegistry.STONE, cursor.id());
        assertEquals(5, cursor.count());
    }

    @Test
    void rightClickTakesHalfThenPlacesOne() {
        Box box = new Box(2);
        box.set(0, stone(7));
        ItemStack cursor = SlotClicks.pickup(box, 0, SlotClicks.RIGHT, ItemStack.empty());
        assertEquals(4, cursor.count(), "ceil(7/2) onto the cursor");
        assertEquals(3, box.get(0).count());

        cursor = SlotClicks.pickup(box, 1, SlotClicks.RIGHT, cursor);
        assertEquals(1, box.get(1).count(), "one item placed");
        assertEquals(3, cursor.count());
    }

    @Test
    void quickMoveTopsUpThenFillsEmpty() {
        Box box = new Box(4);
        box.set(0, stone(20));
        box.set(1, stone(60));
        SlotClicks.quickMove(box, 0, 1, 4);
        assertEquals(64, box.get(1).count(), "existing stack tops up first");
        assertEquals(16, box.get(2).count(), "remainder lands in the next empty");
        assertTrue(box.get(0).isEmpty());
    }

    @Test
    void pickupAllGathersMatchingStacks() {
        Box box = new Box(3);
        box.set(0, stone(10));
        box.set(1, stone(5));
        ItemStack cursor = SlotClicks.pickupAll(box, stone(1));
        assertEquals(16, cursor.count());
        assertTrue(box.get(0).isEmpty() && box.get(1).isEmpty());
    }

    @Test
    void cloneFillsAFullStack() {
        Box box = new Box(1);
        box.set(0, stone(3));
        ItemStack cursor = SlotClicks.clone(box, 0, ItemStack.empty());
        assertEquals(64, cursor.count());
        assertEquals(3, box.get(0).count(), "the source slot is untouched");
    }
}
