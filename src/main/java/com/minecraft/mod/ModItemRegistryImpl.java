package com.minecraft.mod;

import com.minecraft.item.Item;

/** Item registry façade for one mod; delegates to {@link ModRegistries}. */
final class ModItemRegistryImpl implements ItemRegistry {

    private final Logger log;

    ModItemRegistryImpl(Logger log) {
        this.log = log;
    }

    @Override
    public Item register(ItemDefinition def) {
        return ModRegistries.defineItem(def, log);
    }

    @Override
    public Item byId(String id) {
        return ModRegistries.item(id);
    }
}
