package com.minecraft.entity.mob;

import com.minecraft.entity.LivingEntity;
import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.item.ItemRegistry;
import com.minecraft.util.MathUtil;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.World;

/**
 * Axe-swinging raider: a fast melee bruiser that batters down wooden doors to
 * reach the villagers cowering behind them. Forcing a door takes a few seconds
 * of hacking before it bursts open.
 */
public class Vindicator extends Mob {

    private static final double AGGRO_RANGE = 24;
    private static final double ATTACK_RANGE = 2.0;
    private static final int ATTACK_DAMAGE = 9;
    private static final int DOOR_BREAK_TICKS = 60; // 3 s

    private int doorTimer;
    private int[] doorTarget;

    public Vindicator(World world, double x, double y, double z) {
        super(world, 0.6, 1.9, 24, x, y, z);
    }

    @Override
    public boolean hostile() {
        return true;
    }

    @Override
    protected String soundName() {
        return "vindicator";
    }

    @Override
    protected double speedFactor() {
        return 0.85; // noticeably faster than a zombie
    }

    @Override
    public int[][] dropLoot() {
        return new int[][]{{ItemRegistry.IRON_AXE, random.nextInt(2)},
                {ItemRegistry.EMERALD, random.nextInt(2)}};
    }

    @Override
    protected void updateAI(Player player) {
        if (attackCooldown > 0) {
            attackCooldown--;
        }
        LivingEntity target = pickTarget(player);
        if (target == null) {
            wander();
            return;
        }
        double dx = target.x - x;
        double dz = target.z - z;
        targetYaw = (float) Math.atan2(dx, -dz);
        headYaw = targetYaw;
        wishForward = 1;
        double distSq = dx * dx + dz * dz;
        if (distSq < ATTACK_RANGE * ATTACK_RANGE && Math.abs(target.y - y) < 2 && attackCooldown == 0) {
            target.hurt(ATTACK_DAMAGE, x, z);
            attackCooldown = 20;
        }
        breakDoorAhead();
    }

    /** Forces open a closed wooden door directly in the path of travel. */
    private void breakDoorAhead() {
        int fx = MathUtil.floor(x + Math.sin(yaw));
        int fy = MathUtil.floor(y);
        int fz = MathUtil.floor(z - Math.cos(yaw));
        int id = world.getBlockId(fx, fy, fz);
        if (id != BlockRegistry.WOODEN_DOOR) {
            id = world.getBlockId(fx, fy + 1, fz);
            fy += 1;
        }
        if (id != BlockRegistry.WOODEN_DOOR) {
            doorTarget = null;
            doorTimer = 0;
            return;
        }
        if (doorTarget == null || doorTarget[0] != fx || doorTarget[1] != fy || doorTarget[2] != fz) {
            doorTarget = new int[]{fx, fy, fz};
            doorTimer = 0;
        }
        if (++doorTimer >= DOOR_BREAK_TICKS) {
            int meta = world.getMeta(fx, fy, fz);
            world.setBlock(fx, fy, fz, BlockRegistry.WOODEN_DOOR_OPEN, meta);
            int otherY = (meta & 4) != 0 ? fy - 1 : fy + 1;
            if (world.getBlockId(fx, otherY, fz) == BlockRegistry.WOODEN_DOOR) {
                world.setBlock(fx, otherY, fz, BlockRegistry.WOODEN_DOOR_OPEN, world.getMeta(fx, otherY, fz));
            }
            doorTarget = null;
            doorTimer = 0;
        }
    }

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
}
