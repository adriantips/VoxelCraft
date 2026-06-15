package com.minecraft.physics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AABBTest {

    @Test
    void clipYStopsFallingBoxOnTopFace() {
        AABB block = new AABB(0, 0, 0, 1, 1, 1);
        AABB falling = new AABB(0.2, 1.5, 0.2, 0.8, 3.3, 0.8);
        assertEquals(-0.5, block.clipY(falling, -1.0), 1e-9);
    }

    @Test
    void clipYIgnoresBoxOutsideXZRange() {
        AABB block = new AABB(0, 0, 0, 1, 1, 1);
        AABB falling = new AABB(2.2, 1.5, 0.2, 2.8, 3.3, 0.8);
        assertEquals(-1.0, block.clipY(falling, -1.0), 1e-9);
    }

    @Test
    void clipXStopsSidewaysMotion() {
        AABB block = new AABB(2, 0, 0, 3, 1, 1);
        AABB moving = new AABB(0.5, 0.2, 0.2, 1.1, 0.8, 0.8);
        assertEquals(0.9, block.clipX(moving, 5.0), 1e-9);
    }

    @Test
    void clipZStopsMotionInBothDirections() {
        AABB block = new AABB(0, 0, 2, 1, 1, 3);
        AABB moving = new AABB(0.2, 0.2, 0.5, 0.8, 0.8, 1.5);
        assertEquals(0.5, block.clipZ(moving, 2.0), 1e-9);

        AABB other = new AABB(0.2, 0.2, 4.0, 0.8, 0.8, 5.0);
        assertEquals(-1.0, block.clipZ(other, -3.0), 1e-9);
    }

    @Test
    void touchingBoxesDoNotOverlapButBlockFurtherMotion() {
        AABB block = new AABB(1, 0, 0, 2, 1, 1);
        AABB touching = new AABB(0, 0, 0, 1, 1, 1);
        assertEquals(0.0, block.clipX(touching, 0.5), 1e-9);
    }

    @Test
    void intersectsIsExclusiveAtBoundaries() {
        AABB a = new AABB(0, 0, 0, 1, 1, 1);
        AABB touching = new AABB(1, 0, 0, 2, 1, 1);
        AABB overlapping = new AABB(0.5, 0.5, 0.5, 1.5, 1.5, 1.5);
        assertEquals(false, a.intersects(touching));
        assertEquals(true, a.intersects(overlapping));
    }
}
