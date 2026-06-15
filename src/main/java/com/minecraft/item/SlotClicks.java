package com.minecraft.item;

/**
 * The canonical slot-interaction logic, shared by the client inventory screens
 * and the authoritative server so both compute identical results from the same
 * click. Operates on a {@link Container} view plus a cursor stack, returning the
 * new cursor and mutating the container in place. Semantics match Beta-era
 * Minecraft: left click picks/places/merges/swaps; right click takes half or
 * places one; shift-click quick-moves; middle-click clones in creative.
 */
public final class SlotClicks {

    /** Primary (left) and secondary (right) mouse buttons. */
    public static final int LEFT = 0;
    public static final int RIGHT = 1;

    private SlotClicks() {
    }

    /** A linear array of item slots a click can address. */
    public interface Container {
        int size();

        ItemStack get(int index);

        void set(int index, ItemStack stack);
    }

    /**
     * Left/right click against a slot. Returns the new cursor; the container is
     * mutated in place.
     */
    public static ItemStack pickup(Container c, int index, int button, ItemStack cursor) {
        ItemStack inSlot = c.get(index);
        if (button == LEFT) {
            if (cursor.isEmpty()) {
                c.set(index, ItemStack.empty());
                return inSlot;
            }
            if (inSlot.isEmpty()) {
                c.set(index, cursor);
                return ItemStack.empty();
            }
            if (cursor.canStackWith(inSlot)) {
                int leftover = inSlot.grow(cursor.count());
                cursor.shrink(cursor.count() - leftover);
                return cursor.isEmpty() ? ItemStack.empty() : cursor;
            }
            c.set(index, cursor);
            return inSlot;
        }
        // RIGHT
        if (cursor.isEmpty()) {
            if (!inSlot.isEmpty()) {
                ItemStack half = inSlot.split((inSlot.count() + 1) / 2);
                if (inSlot.isEmpty()) {
                    c.set(index, ItemStack.empty());
                }
                return half;
            }
            return cursor;
        }
        if (inSlot.isEmpty()) {
            c.set(index, cursor.split(1));
            return cursor.isEmpty() ? ItemStack.empty() : cursor;
        }
        if (cursor.canStackWith(inSlot) && inSlot.count() < inSlot.maxStack()) {
            inSlot.grow(1);
            cursor.shrink(1);
            return cursor.isEmpty() ? ItemStack.empty() : cursor;
        }
        return cursor;
    }

    /**
     * Shift-click: moves the whole stack at {@code index} into the target slot
     * range {@code [targetStart, targetEnd)}, topping up matching stacks first
     * then filling empties.
     */
    public static void quickMove(Container c, int index, int targetStart, int targetEnd) {
        ItemStack moving = c.get(index);
        if (moving.isEmpty()) {
            return;
        }
        for (int i = targetStart; i < targetEnd && !moving.isEmpty(); i++) {
            ItemStack target = c.get(i);
            if (!target.isEmpty() && target.canStackWith(moving)
                    && target.count() < target.maxStack()) {
                int leftover = target.grow(moving.count());
                moving.shrink(moving.count() - leftover);
            }
        }
        for (int i = targetStart; i < targetEnd && !moving.isEmpty(); i++) {
            if (c.get(i).isEmpty()) {
                c.set(i, moving.copy());
                moving.shrink(moving.count());
            }
        }
        if (moving.isEmpty()) {
            c.set(index, ItemStack.empty());
        }
    }

    /**
     * Double-click pickup-all: gathers every matching, undamaged stack in the
     * container onto the cursor up to a full stack. Returns the new cursor.
     */
    public static ItemStack pickupAll(Container c, ItemStack cursor) {
        if (cursor.isEmpty()) {
            return cursor;
        }
        for (int i = 0; i < c.size() && cursor.count() < cursor.maxStack(); i++) {
            ItemStack stack = c.get(i);
            if (!stack.isEmpty() && cursor.canStackWith(stack)) {
                int want = cursor.maxStack() - cursor.count();
                int take = Math.min(want, stack.count());
                cursor.grow(take);
                stack.shrink(take);
                if (stack.isEmpty()) {
                    c.set(i, ItemStack.empty());
                }
            }
        }
        return cursor;
    }

    /**
     * Creative middle-click clone: replaces the cursor with a full stack of the
     * slot's item. Returns the new cursor (unchanged if the slot is empty).
     */
    public static ItemStack clone(Container c, int index, ItemStack cursor) {
        ItemStack inSlot = c.get(index);
        if (inSlot.isEmpty()) {
            return cursor;
        }
        return new ItemStack(inSlot.id(), inSlot.maxStack());
    }
}
