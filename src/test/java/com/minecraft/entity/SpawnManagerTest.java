package com.minecraft.entity;

import com.minecraft.util.MathUtil;
import com.minecraft.world.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpawnManagerTest {

    private World generatedWorld(Player[] playerOut) {
        World world = new World(1234L);
        world.ensureChunksAround(8, 8, 4, Integer.MAX_VALUE);
        Player player = new Player(world);
        int ground = world.topSolidY(8, 8);
        player.setPosition(8.5, ground + 1, 8.5);
        playerOut[0] = player;
        return world;
    }

    @Test
    void hostilesSpawnAtNightWithinCapAndOnSolidGround() {
        Player[] p = new Player[1];
        World world = generatedWorld(p);
        world.setTime(18000); // midnight
        SpawnManager manager = new SpawnManager(99L);

        for (int i = 0; i < 400; i++) {
            manager.tick(world, p[0]);
        }
        assertTrue(world.mobs().size() <= SpawnManager.HOSTILE_CAP);
        assertTrue(world.mobs().size() > 0, "night should spawn hostiles");
        for (Mob mob : world.mobs()) {
            assertTrue(mob.hostile());
            double dx = mob.x - p[0].x;
            double dz = mob.z - p[0].z;
            assertTrue(Math.sqrt(dx * dx + dz * dz) >= SpawnManager.MIN_SPAWN_DISTANCE - 1,
                    "spawned too close to the player");
            assertTrue(world.getBlock(MathUtil.floor(mob.x),
                            MathUtil.floor(mob.y) - 1, MathUtil.floor(mob.z)).solid,
                    "mob must stand on a solid block");
        }
    }

    @Test
    void noHostilesSpawnAtNoon() {
        Player[] p = new Player[1];
        World world = generatedWorld(p);
        world.setTime(6000); // noon
        SpawnManager manager = new SpawnManager(99L);

        for (int i = 0; i < 200; i++) {
            manager.tick(world, p[0]);
        }
        for (Mob mob : world.mobs()) {
            assertTrue(!mob.hostile(), "daylight spawns must be passive");
        }
        assertTrue(world.mobs().size() <= SpawnManager.PASSIVE_CAP);
    }

    @Test
    void farMobsDespawn() {
        Player[] p = new Player[1];
        World world = generatedWorld(p);
        Mob far = new com.minecraft.entity.mob.Zombie(world, p[0].x + 100, 80, p[0].z);
        world.spawnMob(far);
        new SpawnManager(1L).tick(world, p[0]);
        assertEquals(0, world.mobs().size(), "mob beyond despawn radius is culled");
    }
}
