package com.minecraft.client;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Settings cycling, clamping, and disk round-trip. */
class OptionsTest {

    @Test
    void renderDistanceCyclesThroughAllowedValues() {
        Options options = new Options(null);
        options.renderDistance = 2;
        options.cycleRenderDistance();
        assertEquals(4, options.renderDistance);
        options.renderDistance = 16;
        options.cycleRenderDistance();
        assertEquals(2, options.renderDistance, "should wrap around");
    }

    @Test
    void volumeClampsAndQuantizes() {
        Options options = new Options(null);
        options.masterVolume = 1f;
        options.changeMaster(0.5f);
        assertEquals(1f, options.masterVolume, 1e-6, "cannot exceed 1");
        options.masterVolume = 0f;
        options.changeMaster(-0.5f);
        assertEquals(0f, options.masterVolume, 1e-6, "cannot drop below 0");
        options.masterVolume = 0.5f;
        options.changeMaster(0.1f);
        assertEquals(0.6f, options.masterVolume, 1e-6);
    }

    @Test
    void fovCyclesAndWraps() {
        Options options = new Options(null);
        options.fov = 110;
        options.cycleFov();
        assertEquals(30, options.fov);
    }

    @Test
    void savesAndReloads(@TempDir Path dir) {
        File file = dir.resolve("options.txt").toFile();
        Options saved = new Options(file);
        saved.renderDistance = 12;
        saved.fov = 90;
        saved.masterVolume = 0.3f;
        saved.musicVolume = 0.7f;
        saved.save();
        assertTrue(file.isFile());

        Options loaded = new Options(file);
        loaded.load();
        assertEquals(12, loaded.renderDistance);
        assertEquals(90, loaded.fov);
        assertEquals(0.3f, loaded.masterVolume, 1e-6);
        assertEquals(0.7f, loaded.musicVolume, 1e-6);
    }

    @Test
    void perspectiveAndSlimPersist(@TempDir Path dir) {
        File file = dir.resolve("options.txt").toFile();
        Options saved = new Options(file);
        saved.perspective = 2;
        saved.slimModel = true;
        saved.save();

        Options loaded = new Options(file);
        loaded.load();
        assertEquals(2, loaded.perspective);
        assertTrue(loaded.slimModel);
    }
}
