package com.minecraft.item;

/**
 * Player inventory of 36 slots: 0-8 are the hotbar, 9-35 the main storage.
 * Slots are never null; an unused slot holds {@link ItemStack#empty()}.
 */
public class Inventory {

    public static final int HOTBAR_SIZE = 9;
    public static final int SIZE = 36;
    /** Worn-armor slots, indexed by {@link ArmorType#ordinal()}. */
    public static final int ARMOR_SLOTS = 4;

    private final ItemStack[] slots = new ItemStack[SIZE];
    private final ItemStack[] armor = new ItemStack[ARMOR_SLOTS];

    public Inventory() {
        for (int i = 0; i < SIZE; i++) {
            slots[i] = ItemStack.empty();
        }
        for (int i = 0; i < ARMOR_SLOTS; i++) {
            armor[i] = ItemStack.empty();
        }
    }

    /** Worn armor piece in slot {@code i} (0 helmet .. 3 boots); never null. */
    public ItemStack getArmor(int i) {
        return armor[i];
    }

    public void setArmor(int i, ItemStack stack) {
        armor[i] = stack == null ? ItemStack.empty() : stack;
    }

    /** Sum of armor points across all worn pieces (each point cuts 4% damage). */
    public int totalArmorDefense() {
        int total = 0;
        for (ItemStack stack : armor) {
            if (stack.isEmpty()) {
                continue;
            }
            Item item = ItemRegistry.get(stack.id());
            if (item != null && item.isArmor()) {
                total += item.armorDefense();
            }
        }
        return total;
    }

    /** Wears down every worn piece, clearing any that break. */
    public void damageArmor(int amount) {
        for (int i = 0; i < ARMOR_SLOTS; i++) {
            ItemStack stack = armor[i];
            if (!stack.isEmpty() && stack.addDamage(amount)) {
                armor[i] = ItemStack.empty();
            }
        }
    }

    public ItemStack get(int slot) {
        return slots[slot];
    }

    public void set(int slot, ItemStack stack) {
        slots[slot] = stack == null ? ItemStack.empty() : stack;
    }

    /**
     * Adds items using Minecraft merge semantics: first top up existing
     * stacks of the same id (slots 0-35 in order), then fill empty slots
     * (0-35 in order).
     *
     * @return the leftover that did not fit, 0 when everything was stored
     */
    public int add(int id, int count) {
        if (id == 0 || count <= 0) {
            return 0;
        }
        int max = ItemRegistry.maxStack(id);
        int remaining = count;
        for (int i = 0; i < SIZE && remaining > 0; i++) {
            ItemStack stack = slots[i];
            if (!stack.isEmpty() && stack.id() == id && stack.damage() == 0
                    && stack.count() < max) {
                remaining = stack.grow(remaining);
            }
        }
        for (int i = 0; i < SIZE && remaining > 0; i++) {
            if (slots[i].isEmpty()) {
                int placed = Math.min(remaining, max);
                slots[i] = new ItemStack(id, placed);
                remaining -= placed;
            }
        }
        return remaining;
    }

    /**
     * Adds a whole stack, preserving tool damage. Damaged tools never merge;
     * they only occupy empty slots.
     *
     * @return the leftover count that did not fit
     */
    public int add(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        if (stack.damage() == 0) {
            return add(stack.id(), stack.count());
        }
        for (int i = 0; i < SIZE; i++) {
            if (slots[i].isEmpty()) {
                slots[i] = stack.copy();
                return 0;
            }
        }
        return stack.count();
    }

    /** Total count of a given item id across all slots (ignores damaged tools). */
    public int count(int id) {
        int total = 0;
        for (ItemStack stack : slots) {
            if (!stack.isEmpty() && stack.id() == id && stack.damage() == 0) {
                total += stack.count();
            }
        }
        return total;
    }

    /**
     * Removes up to {@code n} items of an id, lowest slots first.
     *
     * @return the number actually removed
     */
    public int remove(int id, int n) {
        int removed = 0;
        for (int i = 0; i < SIZE && removed < n; i++) {
            ItemStack stack = slots[i];
            if (!stack.isEmpty() && stack.id() == id && stack.damage() == 0) {
                int take = Math.min(n - removed, stack.count());
                stack.shrink(take);
                removed += take;
                if (stack.isEmpty()) {
                    slots[i] = ItemStack.empty();
                }
            }
        }
        return removed;
    }

    /**
     * Removes a single item from the slot, e.g. when a block is placed.
     *
     * @return true if an item was consumed, false if the slot was empty
     */
    public boolean consumeOne(int slot) {
        ItemStack stack = slots[slot];
        if (stack.isEmpty()) {
            return false;
        }
        stack.shrink(1);
        if (stack.isEmpty()) {
            slots[slot] = ItemStack.empty();
        }
        return true;
    }
}
