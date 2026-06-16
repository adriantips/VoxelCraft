package com.minecraft.mod;

/** Entity registry façade for one mod; delegates to {@link ModRegistries}. */
final class ModEntityRegistryImpl implements EntityRegistry {

    private final Logger log;

    ModEntityRegistryImpl(Logger log) {
        this.log = log;
    }

    @Override
    public EntityType register(EntityDefinition def) {
        return ModRegistries.defineEntity(def, log);
    }

    @Override
    public EntityType byId(String id) {
        return ModRegistries.entity(id);
    }
}
