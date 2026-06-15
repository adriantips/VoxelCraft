package com.minecraft.item;

/**
 * A mutable stack of one block or item type held in an inventory slot. Ids
 * below 256 are blocks, 256+ are items (tools, materials). A stack is empty
 * when its count is zero or below, or when it holds air (id 0).
 */
public class ItemStack {

    public static final int MAX_STACK = 64;

    private int id;
    private int count;
    /** Accumulated tool wear; the tool breaks when this reaches durability. */
    private int damage;
    /**
     * Opaque NBT payload carried by the stack (currently a command block's
     * stored command). Null for ordinary stacks; tagged stacks never merge.
     */
    private String tag;

    public ItemStack(int id, int count) {
        this.id = id;
        this.count = count;
    }

    /** Reconstructs a stack with stored wear (used when loading saves). */
    public ItemStack(int id, int count, int damage) {
        this.id = id;
        this.count = count;
        this.damage = damage;
    }

    public int id() {
        return id;
    }

    public int count() {
        return count;
    }

    public int damage() {
        return damage;
    }

    public String tag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    /** True when the stack holds a placeable block rather than an item. */
    public boolean isBlock() {
        return ItemRegistry.isBlock(id);
    }

    /** Per-type stack limit: 64 for most, 1 for tools. */
    public int maxStack() {
        return ItemRegistry.maxStack(id);
    }

    public boolean isEmpty() {
        return count <= 0 || id == 0;
    }

    /**
     * Applies tool or armor wear and empties the stack when durability runs
     * out.
     *
     * @return true if the item broke
     */
    public boolean addDamage(int amount) {
        Item item = ItemRegistry.get(id);
        if (item == null || amount <= 0) {
            return false;
        }
        int max;
        if (item.isTool()) {
            max = item.tier.durability;
        } else if (item.isArmor()) {
            max = item.armorDurability();
        } else {
            return false;
        }
        damage += amount;
        if (damage >= max) {
            count = 0;
            return true;
        }
        return false;
    }

    /**
     * Adds up to {@code n} items, capping the stack at {@link #maxStack()}.
     *
     * @return the leftover that did not fit
     */
    public int grow(int n) {
        int max = maxStack();
        int total = count + n;
        if (total > max) {
            count = max;
            return total - max;
        }
        count = total;
        return 0;
    }

    /** Removes up to {@code n} items, clamping the count at zero. */
    public void shrink(int n) {
        count = Math.max(0, count - n);
    }

    /**
     * Removes up to {@code n} items from this stack and returns them as a
     * new stack with the same id and damage.
     */
    public ItemStack split(int n) {
        int removed = Math.min(n, Math.max(0, count));
        count -= removed;
        ItemStack taken = new ItemStack(id, removed);
        taken.damage = damage;
        taken.tag = tag;
        return taken;
    }

    public boolean canStackWith(ItemStack other) {
        return !isEmpty() && other != null && !other.isEmpty()
                && id == other.id && damage == 0 && other.damage == 0
                && tag == null && other.tag == null;
    }

    public ItemStack copy() {
        ItemStack copy = new ItemStack(id, count);
        copy.damage = damage;
        copy.tag = tag;
        return copy;
    }

    public static ItemStack empty() {
        return new ItemStack(0, 0);
    }
}
