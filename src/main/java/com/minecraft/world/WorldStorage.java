package com.minecraft.world;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Manages the multiple save slots shown on the world-select screen. Each world
 * is a sub-folder of {@code worlds/} containing the usual {@code level.dat} and
 * per-dimension chunk files that {@link SaveLoad} reads and writes.
 */
public final class WorldStorage {

    private final File root;

    public WorldStorage(File root) {
        this.root = root;
    }

    public File root() {
        return root;
    }

    public File dirFor(String name) {
        return new File(root, name);
    }

    public boolean exists(String name) {
        return new File(dirFor(name), "level.dat").isFile();
    }

    /** All saved world names, most-recently-modified first. */
    public List<String> list() {
        List<String> worlds = new ArrayList<>();
        File[] dirs = root.listFiles(File::isDirectory);
        if (dirs == null) {
            return worlds;
        }
        Arrays.sort(dirs, Comparator.comparingLong(
                (File d) -> new File(d, "level.dat").lastModified()).reversed());
        for (File dir : dirs) {
            if (new File(dir, "level.dat").isFile()) {
                worlds.add(dir.getName());
            }
        }
        return worlds;
    }

    /** A name not already in use: "World", "World 2", "World 3", ... */
    public String suggestName() {
        String base = "World";
        if (!exists(base) && !dirFor(base).exists()) {
            return base;
        }
        for (int i = 2; ; i++) {
            String candidate = base + " " + i;
            if (!exists(candidate) && !dirFor(candidate).exists()) {
                return candidate;
            }
        }
    }

    /** Strips characters that would be unsafe in a folder name. */
    public static String sanitize(String name) {
        String cleaned = name.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
        if (cleaned.length() > 32) {
            cleaned = cleaned.substring(0, 32);
        }
        return cleaned.isEmpty() ? "World" : cleaned;
    }

    /** Recursively deletes a world folder. */
    public void delete(String name) {
        deleteRecursively(dirFor(name));
    }

    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        file.delete();
    }
}
