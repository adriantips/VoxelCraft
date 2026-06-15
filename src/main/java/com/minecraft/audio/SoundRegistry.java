package com.minecraft.audio;

import com.minecraft.world.BlockRegistry;

import static com.minecraft.audio.Synth.add;
import static com.minecraft.audio.Synth.bandPass;
import static com.minecraft.audio.Synth.concat;
import static com.minecraft.audio.Synth.decay;
import static com.minecraft.audio.Synth.envelope;
import static com.minecraft.audio.Synth.lowPass;
import static com.minecraft.audio.Synth.noise;
import static com.minecraft.audio.Synth.sine;
import static com.minecraft.audio.Synth.square;
import static com.minecraft.audio.Synth.sweep;
import static com.minecraft.audio.Synth.toPcm;
import static com.minecraft.audio.Synth.toPcmLoop;
import static com.minecraft.audio.Synth.tremolo;

/**
 * Builds every sound the game plays, entirely from {@link Synth} primitives,
 * and registers it with a {@link SoundEngine}. Sounds are grouped the way Beta
 * Minecraft groups them: one dig/step pair per material family, a voice set per
 * mob, plus shared {@code random.*} effects. Block ids map to a material family
 * via {@link #digGroup}.
 */
public final class SoundRegistry {

    // Material families (suffixes of dig.* / step.*).
    public static final String GROUP_STONE = "stone";
    public static final String GROUP_WOOD = "wood";
    public static final String GROUP_GRASS = "grass";
    public static final String GROUP_GRAVEL = "gravel";
    public static final String GROUP_SAND = "sand";
    public static final String GROUP_CLOTH = "cloth";
    public static final String GROUP_GLASS = "glass";

    private SoundRegistry() {
    }

    /** Registers all clips. Safe to call on a disabled engine (no-ops). */
    public static void registerAll(SoundEngine engine) {
        registerMaterial(engine, GROUP_STONE, 0.55, 90, 0.35, 0.18);
        registerMaterial(engine, GROUP_WOOD, 0.45, 160, 0.45, 0.16);
        registerMaterial(engine, GROUP_GRASS, 0.75, 0, 0.0, 0.14);
        registerMaterial(engine, GROUP_GRAVEL, 0.6, 70, 0.2, 0.16);
        registerMaterial(engine, GROUP_SAND, 0.8, 0, 0.0, 0.16);
        registerMaterial(engine, GROUP_CLOTH, 0.88, 0, 0.0, 0.13);
        registerGlass(engine);

        // Player.
        engine.register("player.hurt", toPcm(envelope(
                add(sweep(260, 170, 0.22, 0.6, true), noise(0.22, 0.12, 11)), 0.005, 0.06)));
        engine.register("player.death", toPcm(envelope(
                sweep(240, 90, 0.7, 0.6, true), 0.01, 0.2)));

        // Mob voices: (idle/say, hurt, death) per mob, plus a generic fallback.
        registerVoice(engine, "zombie", 130, 0.32, true);
        registerVoice(engine, "pigman", 150, 0.3, true);
        registerVoice(engine, "creeper", 0, 0, false); // hiss handled below
        registerVoice(engine, "spider", 600, 0.18, false);
        registerVoice(engine, "cow", 170, 0.3, false);
        registerVoice(engine, "pig", 320, 0.28, false);
        registerVoice(engine, "sheep", 360, 0.26, false);
        registerVoice(engine, "chicken", 720, 0.2, false);
        registerVoice(engine, "slime", 200, 0.25, false);
        registerVoice(engine, "generic", 200, 0.28, false);

        // Skeleton: dry bone rattle (a run of short noise clicks).
        engine.register("mob.skeleton.say", toPcm(rattle(5, 31)));
        engine.register("mob.skeleton.hurt", toPcm(rattle(3, 47)));
        engine.register("mob.skeleton.death", toPcm(rattle(8, 53)));

        // Creeper: rising fuse hiss; its death is the explosion.
        engine.register("mob.creeper.say", toPcm(envelope(
                lowPass(noise(0.9, 0.4, 71), 0.2), 0.05, 0.3)));
        engine.register("mob.creeper.hurt", toPcm(envelope(noise(0.2, 0.35, 73), 0.005, 0.08)));

        // Shared effects.
        engine.register("random.click", toPcm(envelope(square(1000, 0.03, 0.3), 0.002, 0.01)));
        engine.register("random.pop", toPcm(envelope(sine(620, 0.06, 0.5), 0.005, 0.02)));
        engine.register("random.bow", toPcm(envelope(lowPass(noise(0.25, 0.4, 91), 0.5), 0.02, 0.12)));
        engine.register("random.break", toPcm(decay(
                add(noise(0.3, 0.4, 97), square(180, 0.3, 0.25)), 9)));
        engine.register("random.fizz", toPcm(envelope(lowPass(noise(0.6, 0.5, 101), 0.1), 0.02, 0.3)));
        engine.register("random.door", toPcm(envelope(
                add(sweep(140, 90, 0.3, 0.4, true), noise(0.3, 0.1, 103)), 0.01, 0.12)));
        engine.register("random.explode", toPcm(explosion()));
        engine.register("random.splash", toPcm(envelope(lowPass(noise(0.4, 0.5, 109), 0.05), 0.01, 0.2)));
        // Eating: a short filtered-noise crunch, plus a low burp on the last bite.
        engine.register("random.eat", toPcm(decay(lowPass(noise(0.05, 0.5, 131), 0.3), 30)));
        engine.register("random.burp", toPcm(envelope(sweep(200, 80, 0.15, 0.5, true), 0.01, 0.05)));
        // Anvil: a sharp metallic clang (high square tone over a noise transient).
        engine.register("random.anvil_use", toPcm(decay(
                add(noise(0.15, 0.4, 137), square(220, 0.15, 0.3)), 12)));

        // Weather.
        engine.register("ambient.rain", toPcmLoop(rainLoop()));
        engine.register("ambient.thunder", toPcm(thunder()));
    }

    /**
     * A seamless 10-second rain bed: band-passed white noise (the hiss of
     * raindrops) gently swelled by a slow LFO. The buffer holds exactly one LFO
     * cycle so it loops with no audible seam.
     */
    private static double[] rainLoop() {
        double[] rain = bandPass(noise(10.0, 0.5, 419), 0.7, 0.25);
        // 0.1 Hz LFO (one full cycle over the 10 s loop), 20% depth.
        tremolo(rain, 0.1, 0.2);
        return rain;
    }

    /**
     * A thunderclap: a 1 ms full-gain noise transient (the crack) followed by a
     * low filtered-noise rumble with a body sweep, decaying over ~2 seconds.
     */
    private static double[] thunder() {
        double[] crack = noise(0.001, 1.0, 421);
        double[] rumble = add(lowPass(noise(2.0, 0.7, 423), 0.95),
                sweep(110, 32, 2.0, 0.5, false));
        decay(rumble, 2.0);
        return envelope(concat(crack, rumble), 0.0005, 0.3);
    }

    /** Dig clip plus a quieter, higher footstep clip for one material family. */
    private static void registerMaterial(SoundEngine engine, String group,
                                         double lpAmount, double toneFreq, double toneAmp,
                                         double seconds) {
        long seed = group.hashCode();
        double[] dig = lowPass(noise(seconds, 0.6, seed), lpAmount);
        if (toneAmp > 0) {
            add(dig, square(toneFreq, seconds, toneAmp));
        }
        decay(dig, 14);
        engine.register("dig." + group, toPcm(dig));

        double[] step = lowPass(noise(seconds * 0.7, 0.35, seed ^ 0x5DEECE66DL), lpAmount);
        decay(step, 22);
        engine.register("step." + group, toPcm(step));
    }

    /** Glass shatters: bright noise with a high tinkle on break. */
    private static void registerGlass(SoundEngine engine) {
        double[] dig = add(noise(0.25, 0.5, 17), sine(2600, 0.25, 0.25));
        add(dig, sine(3300, 0.25, 0.18));
        decay(dig, 16);
        engine.register("dig." + GROUP_GLASS, toPcm(dig));
        engine.register("step." + GROUP_GLASS, toPcm(decay(noise(0.1, 0.3, 19), 25)));
    }

    /**
     * Registers {@code mob.<name>.say/hurt/death}. A voiced mob uses a square
     * tone with vibrato; toneAmp 0 leaves say/hurt unset (the caller supplies
     * its own, like the creeper hiss) but still gives a death thud.
     */
    private static void registerVoice(SoundEngine engine, String name, double freq,
                                      double amp, boolean growl) {
        if (amp > 0) {
            double[] say = tremolo(square(freq, 0.4, amp), growl ? 12 : 18, 0.5);
            envelope(say, 0.02, 0.12);
            engine.register("mob." + name + ".say", toPcm(say));

            double[] hurt = tremolo(sweep(freq * 1.2, freq * 0.8, 0.25, amp, true), 16, 0.4);
            envelope(hurt, 0.005, 0.08);
            engine.register("mob." + name + ".hurt", toPcm(hurt));

            double[] death = tremolo(sweep(freq, freq * 0.5, 0.55, amp, true), 14, 0.4);
            envelope(death, 0.01, 0.2);
            engine.register("mob." + name + ".death", toPcm(death));
        }
    }

    /** A run of dry clicks: skeleton bones. */
    private static double[] rattle(int clicks, long seed) {
        double[][] parts = new double[clicks * 2][];
        for (int i = 0; i < clicks; i++) {
            parts[i * 2] = decay(noise(0.03, 0.5, seed + i), 60);
            parts[i * 2 + 1] = new double[Synth.samples(0.04)]; // gap
        }
        return concat(parts);
    }

    /** Low rumble plus a noise burst with a long tail. */
    private static double[] explosion() {
        double[] body = add(noise(1.1, 0.7, 211), sweep(120, 40, 1.1, 0.5, false));
        decay(body, 5);
        return envelope(body, 0.005, 0.35);
    }

    /**
     * Material family for a block id, used to pick its dig/step/place sound.
     * Defaults to stone for anything unmapped.
     */
    public static String digGroup(int blockId) {
        return switch (blockId) {
            case BlockRegistry.GRASS, BlockRegistry.LEAVES -> GROUP_GRASS;
            case BlockRegistry.DIRT, BlockRegistry.GRAVEL, BlockRegistry.SOUL_SAND -> GROUP_GRAVEL;
            case BlockRegistry.SAND -> GROUP_SAND;
            case BlockRegistry.LOG, BlockRegistry.PLANKS, BlockRegistry.CRAFTING_TABLE,
                    BlockRegistry.WOODEN_DOOR, BlockRegistry.WOODEN_DOOR_OPEN -> GROUP_WOOD;
            case BlockRegistry.GLASS, BlockRegistry.GLOWSTONE -> GROUP_GLASS;
            case BlockRegistry.WOOL -> GROUP_CLOTH;
            default -> GROUP_STONE;
        };
    }
}
