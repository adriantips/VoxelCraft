package com.minecraft.entity.mob;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.item.ItemRegistry;
import com.minecraft.world.World;

/** Melee chaser. Burns in daylight like its Beta counterpart. */
public class Zombie extends Mob {

    private static final double AGGRO_RANGE = 16;
    private static final double ATTACK_RANGE = 1.8;
    private static final int ATTACK_DAMAGE = 4;

    public Zombie(World world, double x, double y, double z) {
        super(world, 0.6, 1.8, 20, x, y, z);
    }

    @Override
    public boolean hostile() {
        return true;
    }

    @Override
    public int[][] dropLoot() {
        return new int[][]{{ItemRegistry.ROTTEN_FLESH, random.nextInt(3)}};
    }

    @Override
    protected String soundName() {
        return "zombie";
    }

    @Override
    protected double speedFactor() {
        return 0.65;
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
        if (player.health > 0 && distSq < AGGRO_RANGE * AGGRO_RANGE && canSee(player)) {
            lookAt(player);
            wishForward = 1;
            if (distSq < ATTACK_RANGE * ATTACK_RANGE
                    && Math.abs(player.y - y) < 2 && attackCooldown == 0) {
                player.hurt(ATTACK_DAMAGE, x, z);
                attackCooldown = 20;
            }
            return;
        }
        // No player target: hunt the nearest villager (and infect it).
        Villager prey = nearestVillager();
        if (prey != null) {
            chaseVillager(prey);
        } else {
            wander();
        }
    }

    /** Closest living villager within aggro range, or null. ZombieVillagers excluded. */
    private Villager nearestVillager() {
        Villager best = null;
        double bestSq = AGGRO_RANGE * AGGRO_RANGE;
        for (Mob mob : world.mobs()) {
            if (mob.health <= 0 || !(mob instanceof Villager villager)) {
                continue;
            }
            double dx = villager.x - x;
            double dy = villager.y - y;
            double dz = villager.z - z;
            double d = dx * dx + dy * dy + dz * dz;
            if (d < bestSq) {
                bestSq = d;
                best = villager;
            }
        }
        return best;
    }

    private void chaseVillager(Villager prey) {
        double dx = prey.x - x;
        double dz = prey.z - z;
        targetYaw = (float) Math.atan2(dx, -dz);
        headYaw = targetYaw;
        wishForward = 1;
        double distSq = dx * dx + dz * dz;
        if (distSq < ATTACK_RANGE * ATTACK_RANGE
                && Math.abs(prey.y - y) < 2 && attackCooldown == 0) {
            attackCooldown = 20;
            // 50% chance the bite converts the villager rather than just hurting.
            if (random.nextBoolean()) {
                prey.removed = true;
                world.queueSpawn(new ZombieVillager(world, prey.x, prey.y, prey.z, prey.profession()));
            } else {
                prey.hurt(ATTACK_DAMAGE, x, z);
            }
        }
    }
}
