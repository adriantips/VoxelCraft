package com.minecraft.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NoiseTest {

    @Test
    void sameSeedProducesIdenticalNoise() {
        Noise a = new Noise(123456789L);
        Noise b = new Noise(123456789L);
        for (int i = 0; i < 200; i++) {
            double x = i * 0.137 - 13.0;
            double y = i * 0.291 + 7.5;
            assertEquals(a.noise(x, y), b.noise(x, y), 0.0, "noise mismatch at " + x + "," + y);
            assertEquals(a.fbm(x, y, 4), b.fbm(x, y, 4), 0.0, "fbm mismatch at " + x + "," + y);
        }
    }

    @Test
    void differentSeedsProduceDifferentNoise() {
        Noise a = new Noise(1L);
        Noise b = new Noise(2L);
        int differing = 0;
        for (int i = 0; i < 100; i++) {
            double x = i * 0.713;
            double y = i * 0.139;
            if (Math.abs(a.noise(x, y) - b.noise(x, y)) > 1e-9) {
                differing++;
            }
        }
        assertTrue(differing > 50, "expected most samples to differ, got " + differing);
    }

    @Test
    void outputIsBounded() {
        Noise noise = new Noise(42L);
        for (int i = 0; i < 1000; i++) {
            double v = noise.fbm(i * 0.0917, i * 0.0531, 4);
            assertTrue(v >= -1.5 && v <= 1.5, "fbm out of range: " + v);
        }
    }
}
