package com.minecraft.audio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Procedural audio synthesis must be deterministic and click-free. */
class SynthTest {

    @Test
    void noiseIsDeterministicForSeed() {
        double[] a = Synth.noise(0.05, 0.5, 1234);
        double[] b = Synth.noise(0.05, 0.5, 1234);
        assertArrayEquals(a, b, "same seed must give identical noise");
        double[] c = Synth.noise(0.05, 0.5, 5678);
        boolean differs = false;
        for (int i = 0; i < a.length; i++) {
            if (a[i] != c[i]) {
                differs = true;
                break;
            }
        }
        assertTrue(differs, "different seeds should differ");
    }

    @Test
    void sampleCountMatchesDuration() {
        assertEquals(Synth.SAMPLE_RATE / 10, Synth.sine(440, 0.1, 0.5).length);
    }

    @Test
    void toPcmFadesEdgesAndClampsLoudSignals() {
        double[] loud = new double[1000];
        java.util.Arrays.fill(loud, 5.0); // far beyond full scale
        short[] pcm = Synth.toPcm(loud);
        // Edge fade means the very first sample is silent.
        assertEquals(0, pcm[0]);
        // The middle is clamped to the 16-bit ceiling, not wrapped.
        assertEquals(32767, pcm[500]);
        // The tail fade leaves the last sample far below the un-faded middle.
        assertTrue(Math.abs(pcm[pcm.length - 1]) < 4000, "tail should fade out");
    }

    @Test
    void lowPassReducesHighFrequencyEnergy() {
        double[] raw = Synth.noise(0.2, 1.0, 9);
        double[] smooth = Synth.lowPass(raw, 0.9);
        assertEquals(raw.length, smooth.length);
        // Smoothed signal has smaller average sample-to-sample jumps.
        double rawJump = meanAbsDelta(raw);
        double smoothJump = meanAbsDelta(smooth);
        assertTrue(smoothJump < rawJump, "low-pass should calm the waveform");
    }

    private static double meanAbsDelta(double[] x) {
        double sum = 0;
        for (int i = 1; i < x.length; i++) {
            sum += Math.abs(x[i] - x[i - 1]);
        }
        return sum / (x.length - 1);
    }
}
