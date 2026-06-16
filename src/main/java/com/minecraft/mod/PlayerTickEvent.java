package com.minecraft.mod;

import com.minecraft.entity.Player;

/** Fired every simulation tick (20 TPS) with the player and world. */
public final class PlayerTickEvent extends ModEvent {

    public final WorldAccessor world;
    public final Player player;

    public PlayerTickEvent(WorldAccessor world, Player player) {
        this.world = world;
        this.player = player;
    }

    @Override
    public EventType type() {
        return EventType.PLAYER_TICK;
    }
}
