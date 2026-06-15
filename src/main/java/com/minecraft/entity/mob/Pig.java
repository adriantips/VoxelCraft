package com.minecraft.entity.mob;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.item.ItemRegistry;
import com.minecraft.world.World;

/** Passive wanderer; sprints away in a panic when hurt. */
public class Pig extends Mob {

    private int panicTicks;

    public Pig(World world, double x, double y, double z) {
        super(world, 0.9, 0.9, 10, x, y, z);
    }

    @Override
    public boolean hostile() {
        return false;
    }

    @Override
    public int[][] dropLoot() {
        return new int[][]{{ItemRegistry.RAW_PORKCHOP, 1 + random.nextInt(3)}};
    }

    @Override
    protected String soundName() {
        return "pig";
    }

    @Override
    protected double speedFactor() {
        return panicTicks > 0 ? 1.0 : 0.45;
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
        panicTicks = 90;
        double dx = x - fromX;
        double dz = z - fromZ;
        if (dx * dx + dz * dz > 1e-6) {
            targetYaw = (float) Math.atan2(dx, -dz);
        } else {
            targetYaw = (float) (random.nextDouble() * Math.PI * 2);
        }
    }
}
