package com.minecraft.entity.mob;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.item.ItemRegistry;
import com.minecraft.util.BlockPos;
import com.minecraft.world.World;

/**
 * Village protector: a slow, heavily-armoured construct that patrols the
 * village and pulps hostile mobs (and a hated player) with a knockback strike.
 * Built by players from the iron T-shape (then permanently neutral) or spawned
 * naturally by a thriving village.
 */
public class IronGolem extends Mob {

    private static final double PATROL_RADIUS = 32.0;
    private static final double THREAT_RANGE = 16.0;
    private static final double ATTACK_RANGE = 2.4;     // 1.5-block reach + bodies
    private static final int ATTACK_COOLDOWN = 20;      // 1.0 s

    /** Village centre this golem guards; null for free (player-built) golems. */
    public BlockPos villageCenter;
    /** Player-built golems never turn on the player. */
    public final boolean playerBuilt;
    /** Set by the village when player reputation drops below -15. */
    public boolean hostileToPlayer;

    public IronGolem(World world, double x, double y, double z) {
        this(world, x, y, z, false);
    }

    public IronGolem(World world, double x, double y, double z, boolean playerBuilt) {
        super(world, 1.4, 2.7, 100, x, y, z);
        this.playerBuilt = playerBuilt;
    }

    /**
     * Tests for the iron-golem T-shape at a just-placed pumpkin (px,py,pz): two
     * iron blocks below it and one to each side of the upper block, in either
     * horizontal axis. On a match the five blocks are cleared and a neutral,
     * player-built golem is returned (not yet added to the world). Otherwise
     * null.
     */
    public static IronGolem tryBuild(World world, int px, int py, int pz) {
        int body = py - 1; // upper iron block, under the pumpkin
        int feet = py - 2; // lower iron block
        int iron = com.minecraft.world.BlockRegistry.IRON_BLOCK;
        if (world.getBlockId(px, body, pz) != iron || world.getBlockId(px, feet, pz) != iron) {
            return null;
        }
        int[][] axes = {{1, 0}, {0, 1}};
        for (int[] a : axes) {
            int ax = a[0];
            int az = a[1];
            if (world.getBlockId(px + ax, body, pz + az) == iron
                    && world.getBlockId(px - ax, body, pz - az) == iron) {
                int air = com.minecraft.world.BlockRegistry.AIR;
                world.setBlock(px, py, pz, air);
                world.setBlock(px, body, pz, air);
                world.setBlock(px, feet, pz, air);
                world.setBlock(px + ax, body, pz + az, air);
                world.setBlock(px - ax, body, pz - az, air);
                return new IronGolem(world, px + 0.5, feet, pz + 0.5, true);
            }
        }
        return null;
    }

    @Override
    public boolean hostile() {
        // Not a night-spawn hostile; it must not count against the mob cap.
        return false;
    }

    @Override
    public boolean persistent() {
        return true;
    }

    @Override
    protected double speedFactor() {
        return 0.45;
    }

    @Override
    protected String soundName() {
        return "irongolem";
    }

    @Override
    public int xpReward() {
        return 5;
    }

    @Override
    public int[][] dropLoot() {
        // Iron ingots, plus a chance of poppies (no flower block yet → omit).
        return new int[][]{{ItemRegistry.IRON_INGOT, 3 + random.nextInt(3)}};
    }

    @Override
    protected void updateAI(Player player) {
        if (attackCooldown > 0) {
            attackCooldown--;
        }
        Mob threat = nearestThreat();
        if (threat != null) {
            attackTarget(threat.x, threat.y, threat.z, threat);
            return;
        }
        if (!playerBuilt && hostileToPlayer && player.health > 0 && distanceSq(player) < THREAT_RANGE * THREAT_RANGE) {
            attackTarget(player.x, player.y, player.z, player);
            return;
        }
        patrol();
    }

    /** Closest hostile mob within threat range, or null. */
    private Mob nearestThreat() {
        Mob best = null;
        double bestSq = THREAT_RANGE * THREAT_RANGE;
        for (Mob mob : world.mobs()) {
            if (mob == this || mob.health <= 0 || !isHostileMob(mob)) {
                continue;
            }
            double dx = mob.x - x;
            double dy = mob.y - y;
            double dz = mob.z - z;
            double d = dx * dx + dy * dy + dz * dz;
            if (d < bestSq) {
                bestSq = d;
                best = mob;
            }
        }
        return best;
    }

    private static boolean isHostileMob(Mob mob) {
        return mob instanceof Zombie || mob instanceof Skeleton
                || mob instanceof Creeper || mob instanceof Spider
                || mob instanceof Pillager || mob instanceof Vindicator;
    }

    /** Walks to a target and clubs it when close, hurling it up and away. */
    private void attackTarget(double tx, double ty, double tz, Object target) {
        double dx = tx - x;
        double dz = tz - z;
        targetYaw = (float) Math.atan2(dx, -dz);
        headYaw = targetYaw;
        wishForward = 1;
        double distSq = dx * dx + dz * dz;
        if (distSq < ATTACK_RANGE * ATTACK_RANGE && Math.abs(ty - y) < 3 && attackCooldown == 0) {
            attackCooldown = ATTACK_COOLDOWN;
            int damage = 7 + random.nextInt(15); // 7..21
            if (target instanceof com.minecraft.entity.LivingEntity victim) {
                victim.hurt(damage, x, z);
                double len = Math.sqrt(distSq);
                if (len > 1e-4) {
                    victim.velX += dx / len * 0.9;
                    victim.velZ += dz / len * 0.9;
                    victim.velY += 0.4;
                }
            }
        }
    }

    /** Wander, staying within patrol range of the guarded village centre. */
    private void patrol() {
        if (villageCenter != null) {
            double dx = villageCenter.centerX() - x;
            double dz = villageCenter.centerZ() - z;
            if (dx * dx + dz * dz > PATROL_RADIUS * PATROL_RADIUS) {
                targetYaw = (float) Math.atan2(dx, -dz);
                headYaw = targetYaw;
                wishForward = 1;
                return;
            }
        }
        wander();
    }
}
