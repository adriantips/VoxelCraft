package com.minecraft.physics;

import com.minecraft.util.MathUtil;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.Chunk;
import com.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public final class Collision {

    private Collision() {
    }

    /** Collision boxes of all solid blocks overlapping the given region. */
    public static List<AABB> collidingBoxes(World world, AABB region) {
        List<AABB> boxes = new ArrayList<>();
        int x0 = MathUtil.floor(region.minX);
        int x1 = MathUtil.floor(region.maxX);
        int y0 = Math.max(0, MathUtil.floor(region.minY));
        int y1 = Math.min(Chunk.HEIGHT - 1, MathUtil.floor(region.maxY));
        int z0 = MathUtil.floor(region.minZ);
        int z1 = MathUtil.floor(region.maxZ);
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    var block = BlockRegistry.get(world.getBlockId(x, y, z));
                    if (block.solid && !block.noCollision) {
                        boxes.add(new AABB(x, y, z, x + 1, y + 1, z + 1));
                    }
                }
            }
        }
        return boxes;
    }
}
