package com.minecraft.entity.mob;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.util.MathUtil;
import com.minecraft.world.World;

/**
 * Wide, low arachnid. Hostile only in darkness (like Beta — it goes neutral
 * in bright light), and climbs vertical walls when its path is blocked.
 */
public class Spider extends Mob {

    private static final double AGGRO_RANGE = 16;
    private static final double ATTACK_RANGE = 1.6;
    private static final int ATTACK_DAMAGE = 2;
    /** Effective brightness (0-1) at or above which the spider stays neutral. */
    private static final float CALM_LIGHT = 0.45f;

    private boolean climbing;

    public Spider(World world, double x, double y, double z) {
        super(world, 1.4, 0.9, 16, x, y, z);
    }

    @Override
    public boolean hostile() {
        return true;
    }

    @Override
    protected String soundName() {
        return "spider";
    }

    @Override
    protected double speedFactor() {
        return 0.9;
    }

    /** Bright light pacifies the spider; darkness (or shade) lets it hunt. */
    private boolean darkEnough() {
        int bx = MathUtil.floor(x);
        int by = MathUtil.floor(y);
        int bz = MathUtil.floor(z);
        float sky = world.skyExposed(bx, by, bz) ? world.daylight() : 0f;
        float block = world.getBlockLight(bx, by, bz) / 15f;
        return Math.max(sky, block) < CALM_LIGHT;
    }

    @Override
    protected void updateAI(Player player) {
        if (attackCooldown > 0) {
            attackCooldown--;
        }
        climbing = false;
        double distSq = distanceSq(player);
        if (darkEnough() && player.health > 0
                && distSq < AGGRO_RANGE * AGGRO_RANGE && canSee(player)) {
            lookAt(player);
            wishForward = 1;
            climbing = horizontalCollision;
            if (distSq < ATTACK_RANGE * ATTACK_RANGE
                    && Math.abs(player.y - y) < 2 && attackCooldown == 0) {
                player.hurt(ATTACK_DAMAGE, x, z);
                attackCooldown = 20;
            }
        } else {
            wander();
        }
    }

    @Override
    protected void postPhysics() {
        // Walls are no obstacle: bumping one while pursuing scales it.
        if (climbing && horizontalCollision) {
            velY = 0.2;
        }
    }
}
