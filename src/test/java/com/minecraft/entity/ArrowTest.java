package com.minecraft.entity;

import com.minecraft.entity.mob.Skeleton;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.World;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArrowTest {

    private World worldWithFloor(int floorY, int radius) {
        World world = new World(0L);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                world.setBlock(x, floorY, z, BlockRegistry.STONE);
            }
        }
        return world;
    }

    @Test
    void arrowDropsUnderGravity() {
        World world = new World(0L);
        Player player = new Player(world);
        player.setPosition(100, 50, 100);
        Skeleton shooter = new Skeleton(world, 0.5, 30, 0.5);

        Arrow arrow = new Arrow(world, shooter, 0.5, 30, 0.5, 1, 0, 0, 1.0);
        double startY = arrow.y;
        for (int i = 0; i < 10; i++) {
            arrow.tick(player, List.of());
        }
        assertTrue(arrow.x > 5, "arrow travels along its direction");
        assertTrue(arrow.y < startY, "gravity pulls the arrow down");
    }

    @Test
    void arrowSticksIntoBlocks() {
        World world = worldWithFloor(10, 4);
        Player player = new Player(world);
        player.setPosition(100, 50, 100);
        Skeleton shooter = new Skeleton(world, 0.5, 20, 0.5);

        Arrow arrow = new Arrow(world, shooter, 0.5, 14, 0.5, 0, -1, 0, 1.0);
        for (int i = 0; i < 10 && !arrow.inGround; i++) {
            arrow.tick(player, List.of());
        }
        assertTrue(arrow.inGround);
        assertTrue(arrow.y > 10.9 && arrow.y < 11.3,
                "arrow parks at the floor surface, y=" + arrow.y);
    }

    @Test
    void arrowDamagesThePlayer() {
        World world = worldWithFloor(10, 4);
        Player player = new Player(world);
        player.setPosition(0.5, 11, 0.5);
        Skeleton shooter = new Skeleton(world, 0.5, 11, -6);

        Arrow arrow = new Arrow(world, shooter, 0.5, 11.9, -2, 0, 0, 1, 1.5);
        for (int i = 0; i < 5 && !arrow.removed; i++) {
            arrow.tick(player, List.of());
        }
        assertTrue(arrow.removed, "arrow is consumed on impact");
        assertEquals(20 - Arrow.DAMAGE, player.health);
    }
}
