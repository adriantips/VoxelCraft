package com.minecraft.mod;

import com.minecraft.entity.Entity;

/**
 * Functional renderer for a modded entity. Called once per frame per visible
 * entity with a {@link MatrixStack} already translated to the camera-relative
 * position; {@code partialTick} is the 0..1 interpolation between simulation
 * ticks for smooth motion.
 */
@FunctionalInterface
public interface EntityRenderer {
    void render(Entity e, MatrixStack matrices, float partialTick);
}
