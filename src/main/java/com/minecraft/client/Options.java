package com.minecraft.client;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

/**
 * Player-facing settings, edited from the options screen and persisted to a
 * plain {@code options.txt} next to the worlds folder. Kept deliberately small:
 * render distance, field of view, and the two audio volumes.
 */
public class Options {

    /** Allowed render distances in chunks (cycled in the options screen). */
    public static final int[] RENDER_DISTANCES = {2, 4, 8, 12, 16};

    public int renderDistance = 8;
    public int fov = 70;
    public float masterVolume = 1f;
    public float musicVolume = 1f;
    /** Cap the frame rate to the monitor refresh; off lets FPS run uncapped. */
    public boolean vsync = true;
    /** Camera viewpoint ordinal (0 first person, 1 third back, 2 third front). */
    public int perspective = 0;
    /** Whether the player's model uses slim (3px) arms. */
    public boolean slimModel = false;

    private final File file;

    public Options(File file) {
        this.file = file;
    }

    /** Steps render distance to the next allowed value, wrapping around. */
    public void cycleRenderDistance() {
        int index = 0;
        for (int i = 0; i < RENDER_DISTANCES.length; i++) {
            if (RENDER_DISTANCES[i] == renderDistance) {
                index = i;
            }
        }
        renderDistance = RENDER_DISTANCES[(index + 1) % RENDER_DISTANCES.length];
    }

    public void cycleFov() {
        fov += 10;
        if (fov > 110) {
            fov = 30;
        }
    }

    public void changeMaster(float delta) {
        masterVolume = clampVolume(masterVolume + delta);
    }

    public void changeMusic(float delta) {
        musicVolume = clampVolume(musicVolume + delta);
    }

    private static float clampVolume(float v) {
        return Math.max(0f, Math.min(1f, Math.round(v * 10) / 10f));
    }

    public void load() {
        if (file == null || !file.isFile()) {
            return;
        }
        try (BufferedReader in = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = in.readLine()) != null) {
                int eq = line.indexOf('=');
                if (eq < 0) {
                    continue;
                }
                String key = line.substring(0, eq).trim();
                String value = line.substring(eq + 1).trim();
                try {
                    switch (key) {
                        case "renderDistance" -> renderDistance = Integer.parseInt(value);
                        case "fov" -> fov = Integer.parseInt(value);
                        case "masterVolume" -> masterVolume = clampVolume(Float.parseFloat(value));
                        case "musicVolume" -> musicVolume = clampVolume(Float.parseFloat(value));
                        case "vsync" -> vsync = Boolean.parseBoolean(value);
                        case "perspective" -> perspective = Integer.parseInt(value);
                        case "slimModel" -> slimModel = Boolean.parseBoolean(value);
                        default -> { /* unknown key, ignore */ }
                    }
                } catch (NumberFormatException ignored) {
                    // Skip malformed values rather than refusing to start.
                }
            }
        } catch (IOException ignored) {
            // Fall back to defaults if the file can't be read.
        }
    }

    public void save() {
        if (file == null) {
            return;
        }
        File dir = file.getParentFile();
        if (dir != null) {
            dir.mkdirs();
        }
        try (BufferedWriter out = new BufferedWriter(new FileWriter(file))) {
            out.write("renderDistance=" + renderDistance);
            out.newLine();
            out.write("fov=" + fov);
            out.newLine();
            out.write("masterVolume=" + masterVolume);
            out.newLine();
            out.write("musicVolume=" + musicVolume);
            out.newLine();
            out.write("vsync=" + vsync);
            out.newLine();
            out.write("perspective=" + perspective);
            out.newLine();
            out.write("slimModel=" + slimModel);
            out.newLine();
        } catch (IOException ignored) {
            // Non-fatal: settings just won't persist this session.
        }
    }
}
