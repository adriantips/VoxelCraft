package com.minecraft.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DayNightTest {

    @Test
    void daylightCurve() {
        World world = new World(0L);
        world.setTime(6000); // noon
        assertEquals(1.0f, world.daylight(), 1e-6);
        world.setTime(18000); // midnight
        assertEquals(0.0f, world.daylight(), 1e-6);
        world.setTime(0); // dawn
        assertEquals(0.5f, world.daylight(), 1e-6);
        world.setTime(12000); // dusk
        assertEquals(0.5f, world.daylight(), 1e-6);
    }

    @Test
    void daylightStaysInRangeAllDay() {
        World world = new World(0L);
        for (int t = 0; t < World.DAY_LENGTH; t += 100) {
            world.setTime(t);
            float d = world.daylight();
            assertTrue(d >= 0 && d <= 1, "daylight out of range at t=" + t);
        }
    }

    @Test
    void timeWrapsAcrossDays() {
        World world = new World(0L);
        world.setTime(World.DAY_LENGTH + 123);
        assertEquals(123, world.timeOfDay());
    }

    @Test
    void skyExposure() {
        World world = new World(0L);
        world.setBlock(0, 10, 0, BlockRegistry.STONE);
        world.setBlock(0, 30, 0, BlockRegistry.STONE);
        assertFalse(world.skyExposed(0, 11, 0), "roof at y=30 shadows y=11");
        assertTrue(world.skyExposed(0, 31, 0));
    }
}
