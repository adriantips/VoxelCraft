package com.minecraft.net;

import com.minecraft.entity.Mob;
import com.minecraft.entity.mob.Chicken;
import com.minecraft.entity.mob.Cow;
import com.minecraft.entity.mob.Creeper;
import com.minecraft.entity.mob.IronGolem;
import com.minecraft.entity.mob.Pig;
import com.minecraft.entity.mob.Pillager;
import com.minecraft.entity.mob.Sheep;
import com.minecraft.entity.mob.Skeleton;
import com.minecraft.entity.mob.Slime;
import com.minecraft.entity.mob.Spider;
import com.minecraft.entity.mob.Villager;
import com.minecraft.entity.mob.Vindicator;
import com.minecraft.entity.mob.Zombie;
import com.minecraft.entity.mob.ZombiePigman;
import com.minecraft.entity.mob.ZombieVillager;
import com.minecraft.world.World;

/**
 * Stable mapping between a mob's concrete class and the small integer sent in
 * {@link Packets.SpawnMob}, plus a factory to rebuild the mob on the client.
 * Client-side mobs are never AI-ticked — their position comes from the server —
 * so the rebuilt instance is purely a render shell.
 */
public enum MobType {
    ZOMBIE,
    SKELETON,
    CREEPER,
    SPIDER,
    SLIME,
    PIG,
    COW,
    SHEEP,
    CHICKEN,
    ZOMBIE_PIGMAN,
    VILLAGER,
    ZOMBIE_VILLAGER,
    IRON_GOLEM,
    PILLAGER,
    VINDICATOR;

    private static final MobType[] VALUES = values();

    /** Returns the type for a live mob, or null if it has no network mapping. */
    public static MobType of(Mob mob) {
        // Subclasses first: ZombieVillager extends Zombie.
        if (mob instanceof ZombieVillager) return ZOMBIE_VILLAGER;
        if (mob instanceof Villager) return VILLAGER;
        if (mob instanceof IronGolem) return IRON_GOLEM;
        if (mob instanceof Pillager) return PILLAGER;
        if (mob instanceof Vindicator) return VINDICATOR;
        if (mob instanceof Zombie) return ZOMBIE;
        if (mob instanceof Skeleton) return SKELETON;
        if (mob instanceof Creeper) return CREEPER;
        if (mob instanceof Spider) return SPIDER;
        if (mob instanceof Slime) return SLIME;
        if (mob instanceof Pig) return PIG;
        if (mob instanceof Sheep) return SHEEP;
        if (mob instanceof Cow) return COW;
        if (mob instanceof Chicken) return CHICKEN;
        if (mob instanceof ZombiePigman) return ZOMBIE_PIGMAN;
        return null;
    }

    public static MobType byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : null;
    }

    /** Builds a render-only mob instance of this type at the given position. */
    public Mob create(World world, double x, double y, double z) {
        return switch (this) {
            case ZOMBIE -> new Zombie(world, x, y, z);
            case SKELETON -> new Skeleton(world, x, y, z);
            case CREEPER -> new Creeper(world, x, y, z);
            case SPIDER -> new Spider(world, x, y, z);
            case SLIME -> new Slime(world, 2, x, y, z);
            case PIG -> new Pig(world, x, y, z);
            case COW -> new Cow(world, x, y, z);
            case SHEEP -> new Sheep(world, x, y, z);
            case CHICKEN -> new Chicken(world, x, y, z);
            case ZOMBIE_PIGMAN -> new ZombiePigman(world, x, y, z);
            case VILLAGER -> new Villager(world, x, y, z);
            case ZOMBIE_VILLAGER -> new ZombieVillager(world, x, y, z);
            case IRON_GOLEM -> new IronGolem(world, x, y, z);
            case PILLAGER -> new Pillager(world, x, y, z);
            case VINDICATOR -> new Vindicator(world, x, y, z);
        };
    }
}
