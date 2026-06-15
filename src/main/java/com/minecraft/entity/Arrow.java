package com.minecraft.entity;

import com.minecraft.world.World;

import java.util.List;

/**
 * Skeleton-fired projectile. Flies under gravity, sticks into the first
 * block it meets, and damages the first living entity crossing its path.
 */
public class Arrow extends Entity {

    public static final int DAMAGE = 4;

    public final LivingEntity shooter;
    public boolean removed;
    public boolean inGround;
    private int life;
    private int stickTicks;

    public Arrow(World world, LivingEntity shooter,
                 double x, double y, double z,
                 double dirX, double dirY, double dirZ, double speed) {
        super(world, 0.25, 0.25);
        this.shooter = shooter;
        setPosition(x, y, z);
        double len = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
        if (len < 1e-9) {
            len = 1;
        }
        velX = dirX / len * speed;
        velY = dirY / len * speed;
        velZ = dirZ / len * speed;
        updateFacing();
    }

    public void tick(Player player, List<Mob> mobs) {
        prevX = x;
        prevY = y;
        prevZ = z;
        life++;
        if (life > 1200) {
            removed = true;
            return;
        }
        if (inGround) {
            if (--stickTicks <= 0) {
                removed = true;
            }
            return;
        }

        double speed = Math.sqrt(velX * velX + velY * velY + velZ * velZ);

        // Fraction of this tick's flight (0..1) until each candidate hit.
        double blockFrac = Double.POSITIVE_INFINITY;
        World.RayHit blockHit = speed < 1e-9 ? null
                : world.raycast(x, y, z, velX, velY, velZ, speed);
        if (blockHit != null) {
            blockFrac = blockHit.t() / speed;
        }

        LivingEntity victim = null;
        double victimFrac = Double.POSITIVE_INFINITY;
        if (shooter != player && player.health > 0) {
            double t = player.boundingBox().grow(0.2).rayIntersect(x, y, z, velX, velY, velZ);
            if (t >= 0 && t <= 1) {
                victim = player;
                victimFrac = t;
            }
        }
        for (Mob mob : mobs) {
            if (mob == shooter || mob.health <= 0) {
                continue;
            }
            double t = mob.boundingBox().grow(0.2).rayIntersect(x, y, z, velX, velY, velZ);
            if (t >= 0 && t <= 1 && t < victimFrac) {
                victim = mob;
                victimFrac = t;
            }
        }

        if (victim != null && victimFrac <= blockFrac) {
            victim.hurt(DAMAGE, x, z);
            removed = true;
            return;
        }
        if (blockHit != null) {
            // Park just short of the surface and stay for a few seconds.
            double frac = Math.max(0, blockFrac - 0.05);
            x += velX * frac;
            y += velY * frac;
            z += velZ * frac;
            velX = velY = velZ = 0;
            inGround = true;
            stickTicks = 100;
            return;
        }

        x += velX;
        y += velY;
        z += velZ;
        velY -= 0.05;
        velX *= 0.99;
        velY *= 0.99;
        velZ *= 0.99;
        updateFacing();
    }

    private void updateFacing() {
        double horiz = Math.sqrt(velX * velX + velZ * velZ);
        yaw = (float) Math.atan2(velX, -velZ);
        pitch = (float) -Math.atan2(velY, horiz);
    }
}
