package com.minecraft.mod;

/** Fired once when a world becomes available, before the first tick. */
public final class WorldLoadEvent extends ModEvent {

    public final WorldAccessor world;

    public WorldLoadEvent(WorldAccessor world) {
        this.world = world;
    }

    @Override
    public EventType type() {
        return EventType.WORLD_LOAD;
    }
}
