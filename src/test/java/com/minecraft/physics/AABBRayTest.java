package com.minecraft.physics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AABBRayTest {

    @Test
    void rayHitsBoxFrontFace() {
        AABB box = new AABB(0, 0, 0, 1, 1, 1);
        double t = box.rayIntersect(0.5, 0.5, -2, 0, 0, 1);
        assertEquals(2.0, t, 1e-9);
    }

    @Test
    void rayMissesToTheSide() {
        AABB box = new AABB(0, 0, 0, 1, 1, 1);
        assertEquals(-1, box.rayIntersect(2.5, 0.5, -2, 0, 0, 1), 1e-9);
    }

    @Test
    void rayPointingAwayMisses() {
        AABB box = new AABB(0, 0, 0, 1, 1, 1);
        assertEquals(-1, box.rayIntersect(0.5, 0.5, -2, 0, 0, -1), 1e-9);
    }

    @Test
    void rayStartingInsideHitsAtZero() {
        AABB box = new AABB(0, 0, 0, 1, 1, 1);
        assertEquals(0.0, box.rayIntersect(0.5, 0.5, 0.5, 0, 0, 1), 1e-9);
    }

    @Test
    void diagonalRayHit() {
        AABB box = new AABB(1, 1, 1, 2, 2, 2);
        double t = box.rayIntersect(0, 0, 0, 1, 1, 1);
        assertEquals(1.0, t, 1e-9, "enters the box at (1,1,1), one direction-length away");
        assertTrue(box.rayIntersect(0, 0, 0, 1, 0.2, 1) < 0);
    }

    @Test
    void axisParallelRayInsideSlabRange() {
        AABB box = new AABB(0, 0, 0, 1, 1, 1);
        assertEquals(-1, box.rayIntersect(0.5, 5, -2, 0, 0, 1), 1e-9,
                "ray above the box must miss even though x/z slabs overlap");
    }
}
