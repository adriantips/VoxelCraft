package com.minecraft.entity.mob;

import com.minecraft.entity.Arrow;
import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.world.World;

/** Ranged attacker: closes to bow range, then volleys arrows. */
public class Skeleton extends Mob {

    private static final double AGGRO_RANGE = 16;
    private static final double HOLD_RANGE = 9;
    private static final int SHOOT_INTERVAL = 50;
    private static final double ARROW_SPEED = 1.4;
    private static final double ARROW_SPREAD = 0.06;

    public Skeleton(World world, double x, double y, double z) {
        super(world, 0.6, 1.8, 20, x, y, z);
    }

    @Override
    public boolean hostile() {
        return true;
    }

    @Override
    protected String soundName() {
        return "skeleton";
    }

    @Override
    protected double speedFactor() {
        return 0.7;
    }

    @Override
    protected boolean burnsInDaylight() {
        return true;
    }

    @Override
    protected void updateAI(Player player) {
        if (attackCooldown > 0) {
            attackCooldown--;
        }
        double distSq = distanceSq(player);
        boolean sees = player.health > 0 && distSq < AGGRO_RANGE * AGGRO_RANGE && canSee(player);
        if (!sees) {
            wander();
            return;
        }
        lookAt(player);
        wishForward = distSq > HOLD_RANGE * HOLD_RANGE ? 1 : 0;
        if (attackCooldown == 0) {
            shoot(player);
            attackCooldown = SHOOT_INTERVAL;
        }
    }

    private void shoot(Player player) {
        double ex = x;
        double ey = y + height * 0.85;
        double ez = z;
        double dx = player.x - ex;
        double dy = player.y + Player.EYE_HEIGHT * 0.6 - ey;
        double dz = player.z - ez;
        dx += random.nextGaussian() * ARROW_SPREAD * Math.abs(dx);
        dz += random.nextGaussian() * ARROW_SPREAD * Math.abs(dz);
        // Lob slightly so gravity does not eat mid-range shots.
        double horiz = Math.sqrt(dx * dx + dz * dz);
        dy += horiz * 0.07;
        world.spawnArrow(new Arrow(world, this, ex, ey, ez, dx, dy, dz, ARROW_SPEED));
    }
}
