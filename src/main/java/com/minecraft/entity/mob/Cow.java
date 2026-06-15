package com.minecraft.entity.mob;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.item.ItemRegistry;
import com.minecraft.world.World;

/** Passive grazer; ambles slowly and bolts when struck. */
public class Cow extends Mob {

    private int panicTicks;

    public Cow(World world, double x, double y, double z) {
        super(world, 0.9, 1.3, 10, x, y, z);
    }

    @Override
    public boolean hostile() {
        return false;
    }

    @Override
    public int[][] dropLoot() {
        return new int[][]{
                {ItemRegistry.RAW_BEEF, 1 + random.nextInt(3)},
                {ItemRegistry.LEATHER, random.nextInt(3)},
        };
    }

    @Override
    protected String soundName() {
        return "cow";
    }

    @Override
    protected double speedFactor() {
        return panicTicks > 0 ? 0.9 : 0.4;
    }

    @Override
    protected void updateAI(Player player) {
        if (panicTicks > 0) {
            panicTicks--;
            wishForward = 1;
            headYaw = yaw;
            headPitch = 0;
            if (horizontalCollision && random.nextInt(4) == 0) {
                targetYaw += (float) ((random.nextDouble() - 0.5) * Math.PI);
            }
        } else {
            wander();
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
