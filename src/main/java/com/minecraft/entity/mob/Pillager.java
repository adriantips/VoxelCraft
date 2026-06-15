package com.minecraft.entity.mob;

import com.minecraft.entity.Arrow;
import com.minecraft.entity.LivingEntity;
import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.world.World;

/**
 * Crossbow-wielding raider. Holds at mid range, takes ~1.5 s to aim, looses an
 * arrow, then reloads for ~1.5 s while strafing. Captains wear an ominous
 * banner; felling one curses the killer with Bad Omen. Pillagers hunt the
 * player, villagers and iron golems alike.
 */
public class Pillager extends Mob {

    private static final double AGGRO_RANGE = 24;
    private static final double HOLD_MIN = 8;
    private static final double HOLD_MAX = 12;
    private static final int AIM_TICKS = 30;
    private static final int RELOAD_TICKS = 30;
    private static final double ARROW_SPEED = 1.5;

    private final boolean captain;
    /** Counts up while aiming; once loaded it counts down through the reload. */
    private int crossbow;
    private boolean loaded;
    private float strafeDir = 1f;

    public Pillager(World world, double x, double y, double z) {
        this(world, x, y, z, false);
    }

    public Pillager(World world, double x, double y, double z, boolean captain) {
        super(world, 0.6, 1.9, 24, x, y, z);
        this.captain = captain;
    }

    public boolean isCaptain() {
        return captain;
    }

    @Override
    public boolean hostile() {
        return true;
    }

    @Override
    protected String soundName() {
        return "pillager";
    }

    @Override
    protected double speedFactor() {
        return 0.6;
    }

    @Override
    public int[][] dropLoot() {
        if (captain) {
            return new int[][]{{com.minecraft.item.ItemRegistry.OMINOUS_BANNER, 1},
                    {com.minecraft.item.ItemRegistry.EMERALD, random.nextInt(2)}};
        }
        return new int[][]{{com.minecraft.item.ItemRegistry.EMERALD, random.nextInt(2)}};
    }

    @Override
    protected void updateAI(Player player) {
        LivingEntity target = pickTarget(player);
        if (target == null) {
            loaded = false;
            crossbow = 0;
            wander();
            return;
        }
        double dx = target.x - x;
        double dz = target.z - z;
        double distSq = dx * dx + dz * dz;
        targetYaw = (float) Math.atan2(dx, -dz);
        headYaw = targetYaw;
        headPitch = 0;

        // Range management: back off if too close, close in if too far, strafe
        // sideways while reloading so the pillager keeps moving.
        if (distSq < HOLD_MIN * HOLD_MIN) {
            targetYaw = (float) Math.atan2(-dx, dz);
            wishForward = 1;
        } else if (distSq > HOLD_MAX * HOLD_MAX) {
            wishForward = 1;
        } else {
            wishForward = 0;
            if (!loaded && random.nextInt(40) == 0) {
                strafeDir = -strafeDir;
            }
            yaw += strafeDir * 0.05f;
        }

        if (!loaded) {
            crossbow++;
            if (crossbow >= AIM_TICKS) {
                loaded = true;
                crossbow = RELOAD_TICKS;
            }
        } else if (distSq < AGGRO_RANGE * AGGRO_RANGE && canSee(target)) {
            shoot(target);
            loaded = false;
            crossbow = 0;
        }
    }

    /** Nearest of the player, a villager, or an iron golem within range. */
    private LivingEntity pickTarget(Player player) {
        LivingEntity best = null;
        double bestSq = AGGRO_RANGE * AGGRO_RANGE;
        if (player.health > 0) {
            double d = distanceSq(player);
            if (d < bestSq) {
                bestSq = d;
                best = player;
            }
        }
        for (Mob mob : world.mobs()) {
            if (mob.health <= 0 || !(mob instanceof Villager || mob instanceof IronGolem)) {
                continue;
            }
            double dx = mob.x - x;
            double dz = mob.z - z;
            double d = dx * dx + dz * dz;
            if (d < bestSq) {
                bestSq = d;
                best = mob;
            }
        }
        return best;
    }

    private boolean canSee(LivingEntity target) {
        double ex = x;
        double ey = y + height * 0.85;
        double dx = target.x - ex;
        double dy = target.y + 0.9 - ey;
        double dz = target.z - z;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        return dist < 1e-6 || world.raycast(ex, ey, z, dx, dy, dz, dist) == null;
    }

    private void shoot(LivingEntity target) {
        double ex = x;
        double ey = y + height * 0.85;
        double dx = target.x - ex;
        double dy = target.y + 0.9 - ey;
        double dz = target.z - z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        dy += horiz * 0.06;
        world.spawnArrow(new Arrow(world, this, ex, ey, z, dx, dy, dz, ARROW_SPEED));
        playSound("mob.pillager.say");
    }
}
