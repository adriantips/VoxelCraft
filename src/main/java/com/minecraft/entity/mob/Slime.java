package com.minecraft.entity.mob;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.world.World;

/**
 * Gelatinous cube that moves in hops and splits into smaller copies when
 * killed. Size is 1 (small), 2 (medium) or 4 (big); health, damage and the
 * bounding box all scale with it.
 */
public class Slime extends Mob {

    private static final double AGGRO_RANGE = 16;

    public final int size;
    private int jumpDelay;
    private boolean jumpNow;
    /** Set true while a fresh child is spawned during a split. */
    public boolean split;

    public Slime(World world, int size, double x, double y, double z) {
        super(world, 0.6 * size, 0.6 * size, size * size, x, y, z);
        this.size = size;
        this.jumpDelay = random.nextInt(20);
    }

    @Override
    public boolean hostile() {
        return true;
    }

    @Override
    protected String soundName() {
        return "slime";
    }

    /** XP scales with size: big (4), medium (2), small (1). */
    @Override
    public int xpReward() {
        return size;
    }

    @Override
    protected double speedFactor() {
        return 0.6 + size * 0.1;
    }

    /** Small slimes are harmless; bigger ones bite for their size. */
    private int attackDamage() {
        return size <= 1 ? 0 : size;
    }

    @Override
    protected boolean wantJump() {
        return jumpNow;
    }

    @Override
    protected void updateAI(Player player) {
        if (attackCooldown > 0) {
            attackCooldown--;
        }
        double distSq = distanceSq(player);
        boolean chase = player.health > 0 && distSq < AGGRO_RANGE * AGGRO_RANGE;
        if (chase) {
            lookAt(player);
            headPitch = 0;
        } else if (random.nextInt(60) == 0) {
            targetYaw = (float) (random.nextDouble() * Math.PI * 2);
        }
        headYaw = yaw;

        jumpNow = false;
        if (onGround) {
            if (jumpDelay > 0) {
                jumpDelay--;
            } else {
                jumpNow = true;
                jumpDelay = (chase ? 10 : 20) + random.nextInt(10);
            }
        }
        // Drift forward through the hop so the cube actually travels.
        wishForward = onGround && !jumpNow ? 0 : 1;

        double reach = width / 2 + 0.6;
        if (chase && attackDamage() > 0 && distSq < reach * reach
                && Math.abs(player.y - y) < size + 1 && attackCooldown == 0) {
            player.hurt(attackDamage(), x, z);
            attackCooldown = 20;
        }
    }

    @Override
    protected void die() {
        if (size <= 1) {
            return;
        }
        int child = size / 2;
        int count = 2 + random.nextInt(2);
        for (int i = 0; i < count; i++) {
            double ox = x + (random.nextDouble() - 0.5) * size;
            double oz = z + (random.nextDouble() - 0.5) * size;
            Slime baby = new Slime(world, child, ox, y, oz);
            baby.split = true;
            world.queueSpawn(baby);
        }
    }
}
