package com.minecraft.net;

import com.minecraft.entity.mob.Creeper;
import com.minecraft.entity.mob.Skeleton;
import com.minecraft.entity.mob.Zombie;
import com.minecraft.world.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/** The mob id mapping must be a stable, invertible round trip. */
class MobTypeTest {

    private final World world = new World(1L);

    @Test
    void classifyMatchesType() {
        assertSame(MobType.ZOMBIE, MobType.of(new Zombie(world, 0, 64, 0)));
        assertSame(MobType.SKELETON, MobType.of(new Skeleton(world, 0, 64, 0)));
        assertSame(MobType.CREEPER, MobType.of(new Creeper(world, 0, 64, 0)));
    }

    @Test
    void idRoundTripRebuildsSameKind() {
        for (MobType type : MobType.values()) {
            assertSame(type, MobType.byId(type.ordinal()), "byId must invert ordinal");
            assertSame(type, MobType.of(type.create(world, 1, 64, 1)),
                    "created mob must classify back to its type");
        }
    }

    @Test
    void createBuildsConcreteClass() {
        assertInstanceOf(Zombie.class, MobType.ZOMBIE.create(world, 0, 64, 0));
        assertInstanceOf(Creeper.class, MobType.CREEPER.create(world, 0, 64, 0));
    }

    @Test
    void outOfRangeIdIsNull() {
        assertNull(MobType.byId(-1));
        assertNull(MobType.byId(99));
    }
}
