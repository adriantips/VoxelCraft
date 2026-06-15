package com.minecraft.entity.mob;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.world.World;

/** Sneaks up, swells for 1.5 seconds, then explodes. */
public class Creeper extends Mob {

    public static final int FUSE_TICKS = 30;
    private static final double AGGRO_RANGE = 16;
    private static final double FUSE_RANGE = 3.0;
    private static final float EXPLOSION_POWER = 3.0f;

    /** 0..FUSE_TICKS; render swells and flashes with this. */
    public int fuse;
    public int prevFuse;
    /** Blast-radius multiplier; lightning charges a creeper to 2 (double size). */
    public int chargedMultiplier = 1;

    public Creeper(World world, double x, double y, double z) {
        super(world, 0.6, 1.7, 20, x, y, z);
    }

    @Override
    public boolean hostile() {
        return true;
    }

    @Override
    protected String soundName() {
        return "creeper";
    }

    /** The explosion is the creeper's death sound. */
    @Override
    protected String deathSoundName() {
        return null;
    }

    @Override
    protected double speedFactor() {
        return 0.7;
    }

    @Override
    protected void updateAI(Player player) {
        prevFuse = fuse;
        double distSq = distanceSq(player);
        boolean sees = player.health > 0 && distSq < AGGRO_RANGE * AGGRO_RANGE && canSee(player);

        if (sees && distSq < FUSE_RANGE * FUSE_RANGE) {
            if (fuse == 0) {
                playSound("mob.creeper.say"); // the fuse hiss begins
            }
            fuse++;
            wishForward = 0;
            lookAt(player);
            if (fuse >= FUSE_TICKS) {
                removed = true;
                world.explode(this, x, y + height / 2, z, EXPLOSION_POWER * chargedMultiplier, player);
            }
            return;
        }

        if (fuse > 0) {
            fuse--;
        }
        if (sees) {
            lookAt(player);
            wishForward = 1;
        } else {
            wander();
        }
    }
}
