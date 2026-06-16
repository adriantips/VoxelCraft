package com.minecraft.mod;

/**
 * Handle returned by {@link EntityRegistry#register} identifying a registered
 * modded entity. Carries the string id, an engine-assigned numeric id, and the
 * source {@link EntityDefinition} so the game can render, tick and drop loot.
 */
public final class EntityType {

    private final int numericId;
    private final EntityDefinition definition;

    public EntityType(int numericId, EntityDefinition definition) {
        this.numericId = numericId;
        this.definition = definition;
    }

    public int numericId() {
        return numericId;
    }

    public String id() {
        return definition.id();
    }

    public EntityDefinition definition() {
        return definition;
    }
}
