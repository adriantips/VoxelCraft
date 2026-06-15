package com.minecraft.entity;

import com.minecraft.audio.Sound;
import com.minecraft.util.MathUtil;
import com.minecraft.world.World;

import java.util.Random;

/**
 * Base mob: shared physics, wander/chase plumbing, death animation and the
 * daylight-burn rule for undead. Subclasses implement {@link #updateAI}.
 */
public abstract class Mob extends LivingEntity {

    private static int nextId = 0;

    /** Despawned, exploded, or finished the death animation. */
    public boolean removed;
    /** Ticks since dying; the corpse tips over and vanishes at 20. */
    public int deathTime;
    public int age;

    // Render state (interpolated between ticks).
    public float prevYaw;
    public float headYaw;
    public float prevHeadYaw;
    public float headPitch;
    /** Walk-cycle phase, advanced by horizontal speed. */
    public float limbSwing;
    /** Smoothed 0..1 walk intensity. */
    public float limbSwingAmount;

    protected final Random random;
    /** Forward input -1..1 along {@link #yaw}, set by AI each tick. */
    protected double wishForward;
    protected float targetYaw;
    protected int wanderTicks;
    protected int idleTicks;
    protected int attackCooldown;

    protected Mob(World world, double width, double height, int maxHealth,
                  double x, double y, double z) {
        super(world, width, height, maxHealth);
        setPosition(x, y, z);
        this.random = new Random(world.seed ^ (++nextId * 0x9E3779B97F4A7C15L));
        this.targetYaw = this.yaw = this.headYaw = (float) (random.nextDouble() * Math.PI * 2);
    }

    /** Sets wishForward/targetYaw/headYaw and performs attacks. */
    protected abstract void updateAI(Player player);

    /** True for night spawns that count against the hostile cap. */
    public abstract boolean hostile();

    /**
     * True for mobs that must not be culled by the distance-based despawn
     * (villagers and golems belong to a village and should persist while it is
     * loaded). They are still removed if their chunk unloads.
     */
    public boolean persistent() {
        return false;
    }

    /**
     * Loot dropped when this mob is killed, as {id, count} pairs. There are no
     * dropped-item entities yet, so the killer awards these straight to their
     * inventory. Counts may use {@link #random}. Default: nothing.
     */
    public int[][] dropLoot() {
        return new int[0][];
    }

    /**
     * Experience awarded to the killer. Hostiles give 5; passives give a small
     * random amount, matching vanilla's 1-3.
     */
    public int xpReward() {
        return hostile() ? 5 : 1 + random.nextInt(3);
    }

    /** Movement strength relative to the player's walk. */
    protected double speedFactor() {
        return 0.6;
    }

    protected boolean burnsInDaylight() {
        return false;
    }

    /** Whether to launch a deliberate jump this tick (slime hop). */
    protected boolean wantJump() {
        return false;
    }

    /** Runs right after the physics step; lets mobs climb or adjust motion. */
    protected void postPhysics() {
    }

    /** Voice family key: drives {@code mob.<key>.say/hurt/death} clips. */
    protected String soundName() {
        return "generic";
    }

    @Override
    protected String hurtSoundName() {
        return "mob." + soundName() + ".hurt";
    }

    @Override
    protected String deathSoundName() {
        return "mob." + soundName() + ".death";
    }

    /** Average ticks between idle vocalizations. */
    protected int ambientRate() {
        return 320;
    }

    public void tick(Player player) {
        prevX = x;
        prevY = y;
        prevZ = z;
        prevYaw = yaw;
        prevHeadYaw = headYaw;
        age++;
        tickTimers();

        if (health <= 0) {
            deathTime++;
            if (deathTime >= 20) {
                removed = true;
            }
            stepPhysics(0, 0, false, 0);
            return;
        }

        updateAI(player);
        yaw = MathUtil.approachAngle(yaw, targetYaw, 0.25f);

        double wishX = 0;
        double wishZ = 0;
        if (wishForward != 0) {
            wishX = Math.sin(yaw) * wishForward;
            wishZ = -Math.cos(yaw) * wishForward;
        }
        // Bumping into a wall while walking triggers the classic auto-jump;
        // some mobs (slimes) also hop deliberately via wantJump().
        boolean jump = (onGround && horizontalCollision && wishForward > 0)
                || (onGround && wantJump());
        stepPhysics(wishX, wishZ, jump, speedFactor());
        postPhysics();

        double horiz = Math.sqrt((x - prevX) * (x - prevX) + (z - prevZ) * (z - prevZ));
        limbSwingAmount += ((float) Math.min(horiz * 4, 1.0) - limbSwingAmount) * 0.4f;
        limbSwing += (float) horiz * 3f;

        if (Sound.active() && random.nextInt(ambientRate()) == 0) {
            playSound("mob." + soundName() + ".say");
        }

        if (burnsInDaylight() && age % 20 == 0
                && world.daylight() > 0.7f
                && world.skyExposed(MathUtil.floor(x), MathUtil.floor(y), MathUtil.floor(z))) {
            hurt(1);
        }
    }

    protected double distanceSq(Player player) {
        double dx = player.x - x;
        double dy = player.y - y;
        double dz = player.z - z;
        return dx * dx + dy * dy + dz * dz;
    }

    /** Points body and head at the player. */
    protected void lookAt(Player player) {
        double dx = player.x - x;
        double dz = player.z - z;
        targetYaw = (float) Math.atan2(dx, -dz);
        headYaw = targetYaw;
        double eyeY = y + height * 0.85;
        double dy = player.y + Player.EYE_HEIGHT - eyeY;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        headPitch = (float) -Math.atan2(dy, horiz);
    }

    /** Line of sight from this mob's eyes to the player's. */
    protected boolean canSee(Player player) {
        double ex = x;
        double ey = y + height * 0.85;
        double ez = z;
        double dx = player.x - ex;
        double dy = player.y + Player.EYE_HEIGHT - ey;
        double dz = player.z - ez;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < 1e-6) {
            return true;
        }
        return world.raycast(ex, ey, ez, dx, dy, dz, dist) == null;
    }

    /** Default idle behavior: amble in random directions with pauses. */
    protected void wander() {
        headPitch = 0;
        if (wanderTicks > 0) {
            wanderTicks--;
            wishForward = 0.7;
            if (horizontalCollision && random.nextInt(8) == 0) {
                targetYaw += (float) ((random.nextDouble() - 0.5) * Math.PI);
            }
        } else if (idleTicks > 0) {
            idleTicks--;
            wishForward = 0;
        } else if (random.nextBoolean()) {
            targetYaw = (float) (random.nextDouble() * Math.PI * 2);
            wanderTicks = 40 + random.nextInt(80);
        } else {
            idleTicks = 20 + random.nextInt(60);
        }
        headYaw = yaw;
    }
}
