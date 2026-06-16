package com.minecraft.mod;

import com.minecraft.entity.Entity;
import com.minecraft.world.World;

/**
 * Functional per-tick behaviour for a modded entity, invoked at the simulation
 * rate (20 TPS) with the live world for sensing and acting.
 */
@FunctionalInterface
public interface EntityAI {
    void tick(Entity e, World world);
}
