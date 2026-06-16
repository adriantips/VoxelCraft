package com.minecraft.mod;

import com.minecraft.block.Block;

/**
 * Mod-facing block registry. {@link #register} allocates a free numeric block
 * id and an atlas tile, runs the definition's texture generator, and installs
 * the block into the game so it can be placed, mined and rendered.
 */
public interface BlockRegistry {

    /**
     * Registers a block.
     *
     * @return the installed game {@link Block}
     * @throws IllegalStateException if the string id is already taken or no
     *                               numeric block id / atlas tile is free
     */
    Block register(BlockDefinition def);

    /** The game block previously registered under this string id, or null. */
    Block byId(String id);
}
