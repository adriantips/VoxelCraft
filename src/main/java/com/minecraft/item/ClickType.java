package com.minecraft.item;

/**
 * The kinds of slot interaction a client can request. The server applies these
 * authoritatively (see {@link SlotClicks}); the {@code button} that accompanies
 * a {@link #PICKUP}/{@link #PICKUP_ALL} distinguishes left from right. Ordinals
 * are the on-the-wire encoding, so order is stable.
 */
public enum ClickType {
    /** Left/right click: pick up, place, merge or swap with the cursor. */
    PICKUP,
    /** Double-click: gather every matching stack onto the cursor. */
    PICKUP_ALL,
    /** Shift-click: auto-move the stack to the best target region. */
    QUICK_MOVE,
    /** Number key: swap the slot with a hotbar slot. */
    SWAP,
    /** Drop key / click outside: throw the cursor or slot item as an entity. */
    THROW,
    /** Creative middle-click: clone a full stack onto the cursor. */
    CLONE;

    private static final ClickType[] VALUES = values();

    public static ClickType byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : PICKUP;
    }
}
