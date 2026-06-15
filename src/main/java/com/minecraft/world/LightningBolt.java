package com.minecraft.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A single lightning strike: a jagged vertical path of points from the sky down
 * to the ground, baked once on spawn, plus a short lifetime that drives the
 * render fade and the world's sky flash. Purely visual/positional — the world
 * applies the strike's gameplay effects (igniting and converting mobs).
 */
public final class LightningBolt {

    /** Ticks the bolt stays alive before it is culled. */
    public static final int LIFETIME = 10;
    /** Blocks of jagged column drawn above the ground impact point. */
    private static final int COLUMN_HEIGHT = 36;

    public final int x;
    public final int z;
    public final int groundY;
    /** Jag points as {x, y, z}, sky-to-ground. */
    public final List<int[]> path = new ArrayList<>();
    public int age;

    LightningBolt(int x, int z, int groundY, Random random) {
        this.x = x;
        this.z = z;
        this.groundY = groundY;
        int topY = Math.min(Chunk.HEIGHT - 1, groundY + COLUMN_HEIGHT);
        int cx = x;
        int cy = topY;
        int cz = z;
        path.add(new int[]{cx, cy, cz});
        // Walk downward in 3-6 block steps, jittering X/Z by -1..1 each step.
        while (cy > groundY) {
            cy -= 3 + random.nextInt(4);
            cx += random.nextInt(3) - 1;
            cz += random.nextInt(3) - 1;
            path.add(new int[]{cx, Math.max(groundY, cy), cz});
        }
    }

    /**
     * Sky brightening 0..1 this bolt contributes: full white for the first two
     * ticks, then a linear fade to nothing over the rest of its life.
     */
    public float flash() {
        if (age < 2) {
            return 1f;
        }
        return Math.max(0f, 1f - (age - 2) / (float) (LIFETIME - 2));
    }

    public boolean dead() {
        return age >= LIFETIME;
    }
}
