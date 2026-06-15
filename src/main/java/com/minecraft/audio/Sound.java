package com.minecraft.audio;

/**
 * Static entry point so pure-logic classes (entities, world) can emit sounds
 * without holding a reference to the renderer or audio engine. When no engine
 * is installed — every unit test, and any headless run — the calls are no-ops,
 * keeping game logic decoupled from whether audio is actually available.
 *
 * <p>Named clips follow Minecraft's {@code category.name} convention, e.g.
 * {@code mob.zombie.hurt}, {@code dig.stone}, {@code random.click}.
 */
public final class Sound {

    private static SoundEngine engine;

    private Sound() {
    }

    public static void setEngine(SoundEngine soundEngine) {
        engine = soundEngine;
    }

    public static boolean active() {
        return engine != null && engine.isEnabled();
    }

    public static void playAt(String name, double x, double y, double z) {
        playAt(name, x, y, z, 1f, 1f);
    }

    public static void playAt(String name, double x, double y, double z, float volume, float pitch) {
        if (engine != null) {
            engine.play(name, x, y, z, volume, pitch);
        }
    }

    public static void play2D(String name) {
        play2D(name, 1f, 1f);
    }

    public static void play2D(String name, float volume, float pitch) {
        if (engine != null) {
            engine.play2D(name, volume, pitch);
        }
    }
}
