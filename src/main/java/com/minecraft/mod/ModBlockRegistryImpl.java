package com.minecraft.mod;

import com.minecraft.block.Block;

/** Block registry façade for one mod; delegates to {@link ModRegistries}. */
final class ModBlockRegistryImpl implements BlockRegistry {

    private final Logger log;

    ModBlockRegistryImpl(Logger log) {
        this.log = log;
    }

    @Override
    public Block register(BlockDefinition def) {
        return ModRegistries.defineBlock(def, log);
    }

    @Override
    public Block byId(String id) {
        return ModRegistries.block(id);
    }
}
