package com.minecraft.entity;

import com.minecraft.world.World;

/**
 * Another player's avatar on a multiplayer client. It is a {@link Mob} only so
 * the existing entity renderer can draw it with the humanoid model; its motion
 * comes entirely from the server (position is set from {@code EntityMove}
 * packets), so the AI hook is a no-op and it is never tick-simulated locally.
 */
public class RemotePlayer extends Mob {

    public final String name;
    /** Held hotbar slot and item, synced from the server for hand rendering. */
    public int heldSlot;
    public com.minecraft.item.ItemStack heldItem = com.minecraft.item.ItemStack.empty();

    /** 64x64 ARGB skin from the server, or null until a Skin packet arrives. */
    public int[] skinPixels;
    public boolean slimModel;
    /** Bumped when the skin changes so the renderer re-uploads the texture. */
    public int skinVersion;

    public RemotePlayer(World world, String name, double x, double y, double z) {
        super(world, Player.WIDTH, Player.HEIGHT, Player.MAX_HEALTH, x, y, z);
        this.name = name;
    }

    @Override
    protected void updateAI(Player player) {
        // Driven by the network, not by AI.
    }

    @Override
    public boolean hostile() {
        return false;
    }
}
