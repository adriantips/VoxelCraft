package com.minecraft.mod;

import com.minecraft.entity.Mob;

/** Fired when a mob dies, after its own loot has been awarded. */
public final class MobDeathEvent extends ModEvent {

    public final WorldAccessor world;
    public final Mob mob;

    public MobDeathEvent(WorldAccessor world, Mob mob) {
        this.world = world;
        this.mob = mob;
    }

    @Override
    public EventType type() {
        return EventType.MOB_DEATH;
    }
}
