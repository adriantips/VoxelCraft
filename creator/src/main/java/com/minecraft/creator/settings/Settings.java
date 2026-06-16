package com.minecraft.creator.settings;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * IDE settings persisted to {@code ~/.minecraft-mod-creator/settings.properties}.
 * Holds the game jar path (compilation classpath), the mods output dir, the JDK
 * home, editor font preferences and a couple of behaviour toggles.
 */
public final class Settings {

    private static final Path DIR = Paths.get(System.getProperty("user.home"), ".minecraft-mod-creator");
    private static final Path FILE = DIR.resolve("settings.properties");

    public String gameJarPath = "";
    public String modsOutputPath = Paths.get("..", "mods").toString();
    public String javaHome = System.getProperty("java.home");
    public int editorFontSize = 14;
    public String editorFontFamily = "JetBrains Mono";
    public boolean autoSaveOnRun = true;
    public boolean autoReloadOnSave = false;

    public static Settings load() {
        Settings s = new Settings();
        Properties p = new Properties();
        if (Files.exists(FILE)) {
            try (InputStream in = Files.newInputStream(FILE)) {
                p.load(in);
            } catch (IOException ignored) {
                // fall back to defaults
            }
            s.gameJarPath = p.getProperty("gameJarPath", s.gameJarPath);
            s.modsOutputPath = p.getProperty("modsOutputPath", s.modsOutputPath);
            s.javaHome = p.getProperty("javaHome", s.javaHome);
            s.editorFontSize = parseInt(p.getProperty("editorFontSize"), s.editorFontSize);
            s.editorFontFamily = p.getProperty("editorFontFamily", s.editorFontFamily);
            s.autoSaveOnRun = Boolean.parseBoolean(p.getProperty("autoSaveOnRun", "true"));
            s.autoReloadOnSave = Boolean.parseBoolean(p.getProperty("autoReloadOnSave", "false"));
        }
        return s;
    }

    public void save() {
        Properties p = new Properties();
        p.setProperty("gameJarPath", gameJarPath);
        p.setProperty("modsOutputPath", modsOutputPath);
        p.setProperty("javaHome", javaHome);
        p.setProperty("editorFontSize", Integer.toString(editorFontSize));
        p.setProperty("editorFontFamily", editorFontFamily);
        p.setProperty("autoSaveOnRun", Boolean.toString(autoSaveOnRun));
        p.setProperty("autoReloadOnSave", Boolean.toString(autoReloadOnSave));
        try {
            Files.createDirectories(DIR);
            try (OutputStream out = Files.newOutputStream(FILE)) {
                p.store(out, "Minecraft Mod Creator settings");
            }
        } catch (IOException e) {
            System.err.println("Could not save settings: " + e.getMessage());
        }
    }

    private static int parseInt(String s, int fallback) {
        try {
            return s == null ? fallback : Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
