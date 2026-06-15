package com.minecraft.audio;

import java.util.Random;

/**
 * Procedural PCM synthesis: every sound in the game is generated here from
 * sine/square/noise primitives rather than loaded from a file. Buffers are
 * 16-bit signed mono {@code short[]} at {@link #SAMPLE_RATE}. Helpers return
 * fresh arrays and never mutate their inputs, so sounds compose by mixing.
 */
public final class Synth {

    public static final int SAMPLE_RATE = 22050;
    /** Short fade applied to every finished sound to kill click on start/stop. */
    private static final int EDGE_FADE = 64;

    private Synth() {
    }

    public static int samples(double seconds) {
        return Math.max(1, (int) (seconds * SAMPLE_RATE));
    }

    /** Sine partial of the given frequency and amplitude (0..1). */
    public static double[] sine(double freq, double seconds, double amp) {
        double[] out = new double[samples(seconds)];
        double step = 2 * Math.PI * freq / SAMPLE_RATE;
        for (int i = 0; i < out.length; i++) {
            out[i] = Math.sin(i * step) * amp;
        }
        return out;
    }

    /** Square wave, harsher than a sine; good for retro mob voices. */
    public static double[] square(double freq, double seconds, double amp) {
        double[] out = new double[samples(seconds)];
        double period = SAMPLE_RATE / freq;
        for (int i = 0; i < out.length; i++) {
            out[i] = (i % period) < period / 2 ? amp : -amp;
        }
        return out;
    }

    /** A frequency sweep from {@code f0} to {@code f1} (square timbre). */
    public static double[] sweep(double f0, double f1, double seconds, double amp, boolean square) {
        int n = samples(seconds);
        double[] out = new double[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double f = f0 + (f1 - f0) * (i / (double) n);
            phase += 2 * Math.PI * f / SAMPLE_RATE;
            double v = square ? (Math.sin(phase) >= 0 ? 1 : -1) : Math.sin(phase);
            out[i] = v * amp;
        }
        return out;
    }

    /** White noise; deterministic for a given seed so builds are reproducible. */
    public static double[] noise(double seconds, double amp, long seed) {
        Random r = new Random(seed);
        double[] out = new double[samples(seconds)];
        for (int i = 0; i < out.length; i++) {
            out[i] = (r.nextDouble() * 2 - 1) * amp;
        }
        return out;
    }

    /**
     * One-pole low-pass; {@code amount} 0 keeps the signal, 1 is heavy
     * smoothing. Turns white noise into the duller rumble of soft materials.
     */
    public static double[] lowPass(double[] in, double amount) {
        double[] out = new double[in.length];
        double a = Math.max(0, Math.min(0.999, amount));
        double prev = 0;
        for (int i = 0; i < in.length; i++) {
            prev = prev * a + in[i] * (1 - a);
            out[i] = prev;
        }
        return out;
    }

    /**
     * One-pole high-pass: the signal minus its low-passed version, leaving the
     * brighter content. Pairs with {@link #lowPass} to band-limit noise.
     */
    public static double[] highPass(double[] in, double amount) {
        double[] low = lowPass(in, amount);
        double[] out = new double[in.length];
        for (int i = 0; i < in.length; i++) {
            out[i] = in[i] - low[i];
        }
        return out;
    }

    /**
     * Band-passes a signal: removes lows (high-pass at {@code lowAmount}) and
     * highs (low-pass at {@code highAmount}). Turns white noise into the hiss of
     * falling rain.
     */
    public static double[] bandPass(double[] in, double lowAmount, double highAmount) {
        return highPass(lowPass(in, highAmount), lowAmount);
    }

    /** Multiplies in an exponential decay envelope (in place). */
    public static double[] decay(double[] in, double rate) {
        for (int i = 0; i < in.length; i++) {
            in[i] *= Math.exp(-rate * i / SAMPLE_RATE);
        }
        return in;
    }

    /** Linear attack/decay envelope over the whole buffer (in place). */
    public static double[] envelope(double[] in, double attackSec, double releaseSec) {
        int attack = samples(attackSec);
        int release = samples(releaseSec);
        for (int i = 0; i < in.length; i++) {
            double g = 1;
            if (i < attack) {
                g = i / (double) attack;
            }
            int tail = in.length - i;
            if (tail < release) {
                g = Math.min(g, tail / (double) release);
            }
            in[i] *= g;
        }
        return in;
    }

    /** Adds {@code b} onto {@code a} (in place, sized to {@code a}). */
    public static double[] add(double[] a, double[] b) {
        int n = Math.min(a.length, b.length);
        for (int i = 0; i < n; i++) {
            a[i] += b[i];
        }
        return a;
    }

    /** Concatenates buffers end to end. */
    public static double[] concat(double[]... parts) {
        int total = 0;
        for (double[] p : parts) {
            total += p.length;
        }
        double[] out = new double[total];
        int o = 0;
        for (double[] p : parts) {
            System.arraycopy(p, 0, out, o, p.length);
            o += p.length;
        }
        return out;
    }

    /** Vibrato: wobbles amplitude at {@code rate} Hz for an organic voice. */
    public static double[] tremolo(double[] in, double rate, double depth) {
        double step = 2 * Math.PI * rate / SAMPLE_RATE;
        for (int i = 0; i < in.length; i++) {
            in[i] *= 1 - depth + depth * (0.5 + 0.5 * Math.sin(i * step));
        }
        return in;
    }

    /**
     * Like {@link #toPcm} but without the edge fades, so a buffer built to wrap
     * cleanly (whole LFO cycles) can be looped seamlessly with no boundary dip.
     */
    public static short[] toPcmLoop(double[] in) {
        short[] out = new short[in.length];
        for (int i = 0; i < in.length; i++) {
            out[i] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, in[i] * 32767));
        }
        return out;
    }

    /**
     * Converts a floating buffer (nominally -1..1) to clamped 16-bit PCM with
     * the standard edge fades applied so no sound starts or ends on a click.
     */
    public static short[] toPcm(double[] in) {
        short[] out = new short[in.length];
        for (int i = 0; i < in.length; i++) {
            double v = in[i];
            double g = 1;
            if (i < EDGE_FADE) {
                g = i / (double) EDGE_FADE;
            }
            if (in.length - i < EDGE_FADE) {
                g = Math.min(g, (in.length - i) / (double) EDGE_FADE);
            }
            v *= g;
            out[i] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, v * 32767));
        }
        return out;
    }
}
