package com.minecraft.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The F5 perspective cycle and its persisted-ordinal mapping. */
class PerspectiveModeTest {

    @Test
    void cyclesFirstBackFrontAndWraps() {
        assertEquals(PerspectiveMode.THIRD_PERSON_BACK, PerspectiveMode.FIRST_PERSON.next());
        assertEquals(PerspectiveMode.THIRD_PERSON_FRONT, PerspectiveMode.THIRD_PERSON_BACK.next());
        assertEquals(PerspectiveMode.FIRST_PERSON, PerspectiveMode.THIRD_PERSON_FRONT.next());
    }

    @Test
    void byIdRoundTripsAndDefaults() {
        for (PerspectiveMode mode : PerspectiveMode.values()) {
            assertEquals(mode, PerspectiveMode.byId(mode.ordinal()));
        }
        assertEquals(PerspectiveMode.FIRST_PERSON, PerspectiveMode.byId(-1));
        assertEquals(PerspectiveMode.FIRST_PERSON, PerspectiveMode.byId(99));
    }

    @Test
    void firstPersonFlag() {
        assertTrue(PerspectiveMode.FIRST_PERSON.isFirstPerson());
        assertFalse(PerspectiveMode.THIRD_PERSON_BACK.isFirstPerson());
        assertFalse(PerspectiveMode.THIRD_PERSON_FRONT.isFirstPerson());
    }
}
