package com.minecraft.mod;

import com.minecraft.item.Item;

/**
 * Mod-facing item registry. {@link #register} allocates a free numeric item id
 * and an atlas tile, runs the definition's sprite generator, and installs the
 * item into the game.
 */
public interface ItemRegistry {

    /**
     * Registers an item.
     *
     * @return the installed game {@link Item}
     * @throws IllegalStateException if the string id is already taken or no
     *                               numeric item id / atlas tile is free
     */
    Item register(ItemDefinition def);

    /** The game item previously registered under this string id, or null. */
    Item byId(String id);
}
