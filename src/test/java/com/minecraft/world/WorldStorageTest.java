package com.minecraft.world;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Save-slot discovery, naming and deletion for the world-select screen. */
class WorldStorageTest {

    private static void fakeWorld(WorldStorage storage, String name) throws IOException {
        File dir = storage.dirFor(name);
        dir.mkdirs();
        // A slot only counts when it has a level.dat.
        assertTrue(new File(dir, "level.dat").createNewFile());
    }

    @Test
    void listsOnlyFoldersWithLevelData(@TempDir Path root) throws IOException {
        WorldStorage storage = new WorldStorage(root.toFile());
        assertTrue(storage.list().isEmpty());

        fakeWorld(storage, "Alpha");
        // A bare folder without level.dat is not a world.
        storage.dirFor("NotAWorld").mkdirs();

        List<String> worlds = storage.list();
        assertEquals(List.of("Alpha"), worlds);
        assertTrue(storage.exists("Alpha"));
        assertFalse(storage.exists("NotAWorld"));
    }

    @Test
    void suggestsUniqueNames(@TempDir Path root) throws IOException {
        WorldStorage storage = new WorldStorage(root.toFile());
        assertEquals("World", storage.suggestName());
        fakeWorld(storage, "World");
        assertEquals("World 2", storage.suggestName());
        fakeWorld(storage, "World 2");
        assertEquals("World 3", storage.suggestName());
    }

    @Test
    void deleteRemovesTheWholeSlot(@TempDir Path root) throws IOException {
        WorldStorage storage = new WorldStorage(root.toFile());
        fakeWorld(storage, "Doomed");
        new File(storage.dirFor("Doomed"), "overworld").mkdirs();
        assertTrue(storage.exists("Doomed"));
        storage.delete("Doomed");
        assertFalse(storage.dirFor("Doomed").exists());
    }

    @Test
    void sanitizeStripsUnsafeCharacters() {
        assertEquals("my_world", WorldStorage.sanitize("my/world"));
        assertEquals("a_b_c", WorldStorage.sanitize("a:b*c"));
        assertEquals("World", WorldStorage.sanitize("   "));
    }
}
