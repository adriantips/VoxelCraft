package com.minecraft.mod;

/**
 * The entry point every mod implements. The {@link com.minecraft.mod.ModLoader}
 * instantiates the class named by {@code META-INF/mod.json} ("entryClass"),
 * casts it to this interface, and drives its lifecycle: {@link #onLoad} once at
 * load time, {@link #onUnload} when the mod is disabled, removed, or hot-reloaded.
 */
public interface ModEntry {

    /** Unique snake_case mod id, e.g. {@code "my_swords"}. */
    String getId();

    /** Human-readable mod name shown in logs and menus. */
    String getName();

    /** Semantic version string, e.g. {@code "1.0.0"}. */
    String getVersion();

    /**
     * Called once when the mod is loaded. Register all blocks, items, recipes,
     * entities and event handlers through {@code ctx} here. {@code ctx.world()}
     * is null during onLoad and only valid inside gameplay events.
     */
    void onLoad(ModContext ctx);

    /** Called when the mod is disabled or removed at runtime (incl. hot reload). */
    void onUnload();
}
