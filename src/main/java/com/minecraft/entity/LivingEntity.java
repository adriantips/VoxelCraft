package com.minecraft.entity;

import com.minecraft.audio.Sound;
import com.minecraft.world.World;

/**
 * An entity with health: the player and all mobs. Centralizes damage,
 * knockback, fall damage and the shared walking physics so every living
 * thing moves with the same rules.
 */
public abstract class LivingEntity extends Entity {

    public final int maxHealth;
    public int health;
    /** Ticks remaining of the post-hit red flash (counts down from 10). */
    public int hurtTime;
    /** Ticks remaining of post-hit invulnerability. */
    public int invulnTicks;
    /** Ticks remaining on fire; deals one damage every second while burning. */
    public int fireTicks;

    protected LivingEntity(World world, double width, double height, int maxHealth) {
        super(world, width, height);
        this.maxHealth = maxHealth;
        this.health = maxHealth;
    }

    /** Damage with no knockback (falls, burning). */
    public boolean hurt(int damage) {
        return hurt(damage, x, z, false);
    }

    /** Damage with horizontal knockback away from the attack origin. */
    public boolean hurt(int damage, double fromX, double fromZ) {
        return hurt(damage, fromX, fromZ, true);
    }

    private boolean hurt(int damage, double fromX, double fromZ, boolean knockback) {
        if (invulnTicks > 0 || health <= 0 || damage <= 0) {
            return false;
        }
        damage = Math.max(0, absorbDamage(damage));
        health -= damage;
        hurtTime = 10;
        invulnTicks = 10;
        if (knockback) {
            double dx = x - fromX;
            double dz = z - fromZ;
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len > 1e-4) {
                velX += dx / len * 0.4;
                velZ += dz / len * 0.4;
            }
            velY += 0.4;
            if (velY > 0.4) {
                velY = 0.4;
            }
        }
        onHurt(fromX, fromZ);
        if (health <= 0) {
            health = 0;
            playSound(deathSoundName());
            die();
        } else {
            playSound(hurtSoundName());
        }
        return true;
    }

    /**
     * Hook to reduce incoming damage before it is applied (e.g. worn armor).
     * Default passes the damage through unchanged.
     */
    protected int absorbDamage(int damage) {
        return damage;
    }

    /** Reaction hook (aggro, panic); runs even for fatal hits. */
    protected void onHurt(double fromX, double fromZ) {
    }

    protected void die() {
    }

    /** Clip played when damaged but surviving; null for silent things. */
    protected String hurtSoundName() {
        return null;
    }

    /** Clip played on the fatal hit. */
    protected String deathSoundName() {
        return null;
    }

    /** Plays a clip at this entity's body centre, if named. */
    protected void playSound(String name) {
        if (name != null) {
            Sound.playAt(name, x, y + height * 0.5, z);
        }
    }

    /** Sets this entity alight for at least {@code ticks} (e.g. lightning). */
    public void ignite(int ticks) {
        fireTicks = Math.max(fireTicks, ticks);
    }

    /** Per-tick timer bookkeeping; call once per tick. */
    protected void tickTimers() {
        if (hurtTime > 0) hurtTime--;
        if (invulnTicks > 0) invulnTicks--;
        if (fireTicks > 0) {
            // Burn damage once a second; the post-hit invuln window keeps it
            // from stacking with other damage sources.
            if (fireTicks % 20 == 0) {
                hurt(1);
            }
            fireTicks--;
        }
    }

    @Override
    protected void onLand(double distance) {
        // Beta formula: ceil(distance - 3), so a 4-block fall deals 1.
        int damage = (int) Math.ceil(distance - 3.0);
        if (damage > 0) {
            hurt(damage);
        }
    }

    /**
     * One tick of walking physics toward a wish direction (unit-ish, world
     * space). Gravity and drag apply after the move, matching Minecraft's
     * order — a fresh jump moves the full 0.42 on its first tick.
     */
    protected void stepPhysics(double wishX, double wishZ, boolean jumping, double speedMultiplier) {
        if (isInWater()) {
            fallDistance = 0;
            double accel = 0.04 * speedMultiplier;
            velX += wishX * accel;
            velZ += wishZ * accel;
            if (jumping) {
                velY += 0.04;
                // Pressed against the shore in water: hop up so the player can
                // actually climb out instead of being stuck at the surface.
                if (horizontalCollision) {
                    velY = 0.3;
                }
            }
            move(velX, velY, velZ);
            velX *= 0.8;
            velZ *= 0.8;
            velY = velY * 0.8 - 0.02;
        } else {
            double accel = (onGround ? 0.1 : 0.02) * speedMultiplier;
            velX += wishX * accel;
            velZ += wishZ * accel;
            if (jumping && onGround) {
                velY = 0.42;
            }
            move(velX, velY, velZ);
            velY = (velY - 0.08) * 0.98;
            double friction = onGround ? 0.546 : 0.91;
            velX *= friction;
            velZ *= friction;
        }
    }
}
