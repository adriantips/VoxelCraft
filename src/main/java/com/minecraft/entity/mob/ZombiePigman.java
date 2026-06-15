package com.minecraft.entity.mob;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.world.World;

/**
 * Neutral Nether humanoid. Ambles peacefully until struck, then chases and
 * hits hard for a while (the classic "anger" timer). Group aggro is not
 * modelled yet — only the one that was hit turns hostile.
 */
public class ZombiePigman extends Mob {

    private static final double AGGRO_RANGE = 16;
    private static final double ATTACK_RANGE = 1.8;
    private static final int ATTACK_DAMAGE = 5;
    private static final int ANGER_DURATION = 400;

    private int angerTicks;

    public ZombiePigman(World world, double x, double y, double z) {
        super(world, 0.6, 1.8, 20, x, y, z);
    }

    /** Neutral: counts against the passive cap, never burns in daylight. */
    @Override
    public boolean hostile() {
        return false;
    }

    @Override
    protected String soundName() {
        return "pigman";
    }

    public boolean isAngered() {
        return angerTicks > 0;
    }

    @Override
    protected double speedFactor() {
        return angerTicks > 0 ? 0.75 : 0.5;
    }

    @Override
    public boolean hurt(int damage, double fromX, double fromZ) {
        boolean applied = super.hurt(damage, fromX, fromZ);
        if (applied) {
            angerTicks = ANGER_DURATION;
        }
        return applied;
    }

    @Override
    public boolean hurt(int damage) {
        boolean applied = super.hurt(damage);
        if (applied) {
            angerTicks = ANGER_DURATION;
        }
        return applied;
    }

    @Override
    protected void updateAI(Player player) {
        if (attackCooldown > 0) {
            attackCooldown--;
        }
        if (angerTicks > 0) {
            angerTicks--;
        }
        double distSq = distanceSq(player);
        if (angerTicks > 0 && player.health > 0
                && distSq < AGGRO_RANGE * AGGRO_RANGE && canSee(player)) {
            lookAt(player);
            wishForward = 1;
            if (distSq < ATTACK_RANGE * ATTACK_RANGE
                    && Math.abs(player.y - y) < 2 && attackCooldown == 0) {
                player.hurt(ATTACK_DAMAGE, x, z);
                attackCooldown = 20;
            }
        } else {
            wander();
        }
    }
}
