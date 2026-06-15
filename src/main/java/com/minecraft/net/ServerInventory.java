package com.minecraft.net;

import com.minecraft.item.ClickType;
import com.minecraft.item.Inventory;
import com.minecraft.item.ItemStack;
import com.minecraft.item.SlotClicks;

import java.util.ArrayList;
import java.util.List;

/**
 * One connected player's authoritative inventory on the server: the 36-slot
 * main inventory plus the item riding the cursor. Clicks arrive as intents and
 * are resolved here with the same {@link SlotClicks} engine the client runs, so
 * the optimistic client state and the authoritative result agree. The set of
 * slots a click changed is reported so the server can send minimal updates.
 */
public final class ServerInventory implements SlotClicks.Container {

    public static final int SIZE = Inventory.SIZE;

    public final Inventory inventory = new Inventory();
    private ItemStack cursor = ItemStack.empty();

    @Override
    public int size() {
        return SIZE;
    }

    @Override
    public ItemStack get(int index) {
        return inventory.get(index);
    }

    @Override
    public void set(int index, ItemStack stack) {
        inventory.set(index, stack);
    }

    public ItemStack cursor() {
        return cursor;
    }

    public void setCursor(ItemStack stack) {
        cursor = stack == null ? ItemStack.empty() : stack;
    }

    /** Adds items with standard merge semantics (used to seed a player). */
    public void add(int id, int count) {
        inventory.add(id, count);
    }

    /** A deep copy of all slots, for sending the full inventory to a client. */
    public ItemStack[] snapshot() {
        ItemStack[] copy = new ItemStack[SIZE];
        for (int i = 0; i < SIZE; i++) {
            copy[i] = inventory.get(i).copy();
        }
        return copy;
    }

    /**
     * Resolves a click. The client-supplied cursor seeds the cursor (the slots
     * stay authoritative), the action runs through the shared engine, and the
     * indices whose contents changed are returned for {@code SlotUpdate}s; the
     * new cursor is read back from {@link #cursor()}.
     */
    public List<Integer> applyClick(int slotIndex, int button, ClickType type, ItemStack clientCursor) {
        cursor = clientCursor == null ? ItemStack.empty() : clientCursor;
        if (slotIndex < 0 || slotIndex >= SIZE) {
            return List.of();
        }
        ItemStack[] before = snapshot();
        switch (type) {
            case PICKUP -> cursor = SlotClicks.pickup(this, slotIndex, button, cursor);
            case PICKUP_ALL -> cursor = SlotClicks.pickupAll(this, cursor);
            case QUICK_MOVE -> {
                // Shift-click hops between the hotbar and the main store.
                if (slotIndex < Inventory.HOTBAR_SIZE) {
                    SlotClicks.quickMove(this, slotIndex, Inventory.HOTBAR_SIZE, SIZE);
                } else {
                    SlotClicks.quickMove(this, slotIndex, 0, Inventory.HOTBAR_SIZE);
                }
            }
            case SWAP -> swap(slotIndex, button); // button carries the hotbar index
            case CLONE -> cursor = SlotClicks.clone(this, slotIndex, cursor);
            case THROW -> set(slotIndex, ItemStack.empty()); // dropped entity not modelled
        }
        List<Integer> changed = new ArrayList<>();
        for (int i = 0; i < SIZE; i++) {
            if (!sameStack(before[i], inventory.get(i))) {
                changed.add(i);
            }
        }
        return changed;
    }

    private void swap(int slotIndex, int hotbar) {
        if (hotbar < 0 || hotbar >= Inventory.HOTBAR_SIZE) {
            return;
        }
        ItemStack a = inventory.get(slotIndex);
        ItemStack b = inventory.get(hotbar);
        inventory.set(slotIndex, b);
        inventory.set(hotbar, a);
    }

    private static boolean sameStack(ItemStack a, ItemStack b) {
        if (a.isEmpty() && b.isEmpty()) {
            return true;
        }
        return a.id() == b.id() && a.count() == b.count() && a.damage() == b.damage();
    }
}
