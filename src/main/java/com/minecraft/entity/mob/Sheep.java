package com.minecraft.entity.mob;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.item.ItemRegistry;
import com.minecraft.util.MathUtil;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.World;

/**
 * Passive grazer with a wool coat. Sheared sheep regrow their wool by eating
 * grass blocks (which turn to dirt), matching the classic behaviour.
 */
public class Sheep extends Mob {

    /** 0-15 dye index; spawns are mostly white with rare natural tints. */
    public final int woolColor;
    public boolean sheared;
    private int panicTicks;
    private int eatCooldown;

    public Sheep(World world, double x, double y, double z) {
        super(world, 0.9, 1.3, 8, x, y, z);
        this.woolColor = rollColor();
    }

    private int rollColor() {
        int roll = random.nextInt(100);
        if (roll < 82) return 0;       // white
        if (roll < 87) return 8;       // light gray
        if (roll < 92) return 7;       // gray
        if (roll < 97) return 15;      // black
        if (roll < 99) return 12;      // brown
        return 6;                      // pink
    }

    @Override
    public boolean hostile() {
        return false;
    }

    @Override
    public int[][] dropLoot() {
        if (sheared) {
            return new int[][]{{ItemRegistry.RAW_MUTTON, 1 + random.nextInt(2)}};
        }
        return new int[][]{
                {ItemRegistry.RAW_MUTTON, 1 + random.nextInt(2)},
                {BlockRegistry.WOOL, 1},
        };
    }

    @Override
    protected String soundName() {
        return "sheep";
    }

    @Override
    protected double speedFactor() {
        return panicTicks > 0 ? 0.9 : 0.4;
    }

    /** Removes the coat and returns the wool count dropped (0 if already bare). */
    public int shear() {
        if (sheared) {
            return 0;
        }
        sheared = true;
        return 1 + random.nextInt(3);
    }

    /** Eats the grass underfoot if sheared, restoring the coat. Testable. */
    public boolean tryEatGrass() {
        if (!sheared) {
            return false;
        }
        int bx = MathUtil.floor(x);
        int bz = MathUtil.floor(z);
        int by = MathUtil.floor(y) - 1;
        if (world.getBlockId(bx, by, bz) == BlockRegistry.GRASS) {
            world.setBlock(bx, by, bz, BlockRegistry.DIRT);
            sheared = false;
            return true;
        }
        return false;
    }

    @Override
    protected void updateAI(Player player) {
        if (eatCooldown > 0) {
            eatCooldown--;
        }
        if (panicTicks > 0) {
            panicTicks--;
            wishForward = 1;
            headYaw = yaw;
            headPitch = 0;
            if (horizontalCollision && random.nextInt(4) == 0) {
                targetYaw += (float) ((random.nextDouble() - 0.5) * Math.PI);
            }
            return;
        }
        wander();
        if (sheared && eatCooldown == 0 && wishForward == 0 && random.nextInt(40) == 0) {
            tryEatGrass();
            eatCooldown = 200;
        }
    }

    @Override
    protected void onHurt(double fromX, double fromZ) {
        panicTicks = 80;
        double dx = x - fromX;
        double dz = z - fromZ;
        if (dx * dx + dz * dz > 1e-6) {
            targetYaw = (float) Math.atan2(dx, -dz);
        } else {
            targetYaw = (float) (random.nextDouble() * Math.PI * 2);
        }
    }
}
