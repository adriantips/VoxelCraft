package com.minecraft.mod;

import com.minecraft.entity.Player;

/**
 * Fired before a block is removed by the player. Cancel to keep the block in
 * place. {@code blockId} is the block being broken at ({@code x},{@code y},
 * {@code z}).
 */
public final class BlockBreakEvent extends ModEvent {

    public final WorldAccessor world;
    public final Player player;
    public final int x;
    public final int y;
    public final int z;
    public final int blockId;

    public BlockBreakEvent(WorldAccessor world, Player player, int x, int y, int z, int blockId) {
        this.world = world;
        this.player = player;
        this.x = x;
        this.y = y;
        this.z = z;
        this.blockId = blockId;
    }

    @Override
    public EventType type() {
        return EventType.BLOCK_BREAK;
    }

    @Override
    public boolean isCancellable() {
        return true;
    }
}
