package com.minecraft.mod;

/**
 * Mod-facing entity registry. {@link #register} assigns a numeric entity id and
 * stores the definition's renderer, AI and loot table for the game to drive.
 */
public interface EntityRegistry {

    EntityType register(EntityDefinition def);

    /** The entity type previously registered under this string id, or null. */
    EntityType byId(String id);
}
