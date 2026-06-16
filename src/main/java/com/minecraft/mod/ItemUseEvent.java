package com.minecraft.mod;

import com.minecraft.entity.Player;

/**
 * Fired when the player uses (right-clicks with) an item. Cancel to suppress the
 * default use behaviour. The target block position is the looked-at block, or
 * {@code -1} coordinates when the player is aiming at nothing.
 */
public final class ItemUseEvent extends ModEvent {

    public final WorldAccessor world;
    public final Player player;
    public final int itemId;
    public final int targetX;
    public final int targetY;
    public final int targetZ;

    public ItemUseEvent(WorldAccessor world, Player player, int itemId,
                        int targetX, int targetY, int targetZ) {
        this.world = world;
        this.player = player;
        this.itemId = itemId;
        this.targetX = targetX;
        this.targetY = targetY;
        this.targetZ = targetZ;
    }

    @Override
    public EventType type() {
        return EventType.ITEM_USE;
    }

    @Override
    public boolean isCancellable() {
        return true;
    }
}
