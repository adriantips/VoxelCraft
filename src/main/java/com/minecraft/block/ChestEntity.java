package com.minecraft.block;

import com.minecraft.item.ItemStack;

/**
 * Per-chest storage: a flat array of slots, kept in the World keyed by block
 * position like {@link FurnaceEntity}. A single chest is 27 slots (3 rows of
 * nine), matching the player's main inventory width.
 */
public class ChestEntity {

    public static final int SIZE = 27;

    private final ItemStack[] slots = new ItemStack[SIZE];

    public ChestEntity() {
        for (int i = 0; i < SIZE; i++) {
            slots[i] = ItemStack.empty();
        }
    }

    public ItemStack get(int slot) {
        return slots[slot];
    }

    public void set(int slot, ItemStack stack) {
        slots[slot] = stack == null ? ItemStack.empty() : stack;
    }

    /** Drops the first item into the first free (or matching) slot. */
    public boolean add(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return true;
        }
        for (int i = 0; i < SIZE; i++) {
            if (slots[i].isEmpty()) {
                slots[i] = stack;
                return true;
            }
        }
        return false;
    }

    public boolean isEmpty() {
        for (ItemStack stack : slots) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
