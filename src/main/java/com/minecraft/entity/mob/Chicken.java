package com.minecraft.entity.mob;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.item.ItemRegistry;
import com.minecraft.world.World;

/** Tiny passive bird: flaps to break its fall and lays eggs periodically. */
public class Chicken extends Mob {

    private static final int EGG_MIN = 6000;
    private static final int EGG_MAX = 12000;
    /** Flapping caps downward speed, so chickens drift rather than plummet. */
    private static final double FLAP_TERMINAL = -0.1;

    private int eggTimer;
    private int panicTicks;
    /** Set the tick an egg is laid; consumed by the spawn/host code. */
    public boolean laidEgg;

    public Chicken(World world, double x, double y, double z) {
        super(world, 0.4, 0.7, 4, x, y, z);
        this.eggTimer = EGG_MIN + random.nextInt(EGG_MAX - EGG_MIN);
    }

    @Override
    public boolean hostile() {
        return false;
    }

    @Override
    public int[][] dropLoot() {
        return new int[][]{
                {ItemRegistry.RAW_CHICKEN, 1},
                {ItemRegistry.FEATHER, random.nextInt(3)},
        };
    }

    @Override
    protected String soundName() {
        return "chicken";
    }

    @Override
    protected double speedFactor() {
        return panicTicks > 0 ? 0.8 : 0.35;
    }

    @Override
    protected void updateAI(Player player) {
        laidEgg = false;
        if (--eggTimer <= 0) {
            laidEgg = true;
            eggTimer = EGG_MIN + random.nextInt(EGG_MAX - EGG_MIN);
        }
        if (panicTicks > 0) {
            panicTicks--;
            wishForward = 1;
            headYaw = yaw;
            headPitch = 0;
        } else {
            wander();
        }
    }

    @Override
    protected void postPhysics() {
        if (!onGround && velY < FLAP_TERMINAL) {
            velY = FLAP_TERMINAL;
        }
    }

    @Override
    protected void onHurt(double fromX, double fromZ) {
        panicTicks = 60;
        double dx = x - fromX;
        double dz = z - fromZ;
        if (dx * dx + dz * dz > 1e-6) {
            targetYaw = (float) Math.atan2(dx, -dz);
        }
    }
}
