package com.minecraft.mod;

import java.net.URLClassLoader;
import java.util.List;

/**
 * A mod that has been instantiated and (usually) loaded: its {@link ModEntry},
 * the class loader it came from, its context, and the dependency ids it declared
 * in {@code mod.json}.
 */
public final class LoadedMod {

    public final String id;
    public final String name;
    public final String version;
    public final ModEntry entry;
    public final URLClassLoader loader;
    public final ModContext context;
    public final List<String> dependencies;
    public final String source;

    LoadedMod(ModEntry entry, URLClassLoader loader, ModContext context,
              List<String> dependencies, String source) {
        this.entry = entry;
        this.loader = loader;
        this.context = context;
        this.dependencies = dependencies;
        this.source = source;
        this.id = entry.getId();
        this.name = entry.getName();
        this.version = entry.getVersion();
    }

    /** Closes the underlying class loader (best effort). */
    void closeLoader() {
        try {
            loader.close();
        } catch (Exception ignored) {
            // best effort
        }
    }
}
