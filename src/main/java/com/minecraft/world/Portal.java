package com.minecraft.world;

import com.minecraft.block.Block;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Nether portal frames: lighting an obsidian rectangle and building a
 * destination portal on arrival. A frame is a vertical ring of obsidian with
 * an air interior at least 2 wide and 3 tall; the interior fills with portal
 * blocks. Detection floods the interior plane and fails if it leaks past the
 * obsidian (an incomplete frame).
 */
public final class Portal {

    private static final int MAX_INTERIOR = 100;

    private Portal() {
    }

    /**
     * Tries to light a portal whose interior contains (x, y, z), testing both
     * the X and Z plane orientations. Returns true if a valid frame was filled.
     */
    public static boolean ignite(World world, int x, int y, int z) {
        return tryAxis(world, x, y, z, 1, 0) || tryAxis(world, x, y, z, 0, 1);
    }

    private static boolean tryAxis(World world, int sx, int sy, int sz, int dax, int daz) {
        Set<Long> visited = new HashSet<>();
        List<int[]> interior = new ArrayList<>();
        Deque<int[]> stack = new ArrayDeque<>();
        stack.push(new int[]{sx, sy, sz});

        while (!stack.isEmpty()) {
            int[] c = stack.pop();
            long key = (c[0] & 0x3FFFFFFL) | ((long) (c[2] & 0x3FFFFFFL) << 26) | ((long) (c[1] & 0x1FF) << 52);
            if (!visited.add(key)) {
                continue;
            }
            Block block = world.getBlock(c[0], c[1], c[2]);
            if (block.id == BlockRegistry.OBSIDIAN) {
                continue; // a valid boundary
            }
            if (block.id != BlockRegistry.AIR && block.id != BlockRegistry.NETHER_PORTAL) {
                return false; // leaked out of the frame
            }
            interior.add(c);
            if (interior.size() > MAX_INTERIOR) {
                return false; // unbounded — not a frame
            }
            stack.push(new int[]{c[0], c[1] + 1, c[2]});
            stack.push(new int[]{c[0], c[1] - 1, c[2]});
            stack.push(new int[]{c[0] + dax, c[1], c[2] + daz});
            stack.push(new int[]{c[0] - dax, c[1], c[2] - daz});
        }

        if (interior.isEmpty()) {
            return false;
        }
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        int minA = Integer.MAX_VALUE;
        int maxA = Integer.MIN_VALUE;
        for (int[] c : interior) {
            int a = dax != 0 ? c[0] : c[2];
            minY = Math.min(minY, c[1]);
            maxY = Math.max(maxY, c[1]);
            minA = Math.min(minA, a);
            maxA = Math.max(maxA, a);
        }
        int width = maxA - minA + 1;
        int height = maxY - minY + 1;
        if (width < 2 || height < 3 || width > 23 || height > 23) {
            return false;
        }
        for (int[] c : interior) {
            world.setBlock(c[0], c[1], c[2], BlockRegistry.NETHER_PORTAL);
        }
        return true;
    }

    /**
     * Scans downward from {@code topY} at column (x, z) for the first solid,
     * non-liquid block with two air blocks above it, returning that feet level,
     * or -1 if the column has no standable surface. Used to drop a destination
     * portal onto real ground instead of floating it at the source Y.
     */
    public static int findGround(World world, int x, int z, int topY) {
        for (int y = Math.min(topY, Chunk.HEIGHT - 3); y > 2; y--) {
            int id = world.getBlockId(x, y, z);
            boolean solid = id != BlockRegistry.AIR && id != BlockRegistry.LAVA
                    && id != BlockRegistry.WATER && id != BlockRegistry.NETHER_PORTAL;
            if (solid
                    && world.getBlockId(x, y + 1, z) == BlockRegistry.AIR
                    && world.getBlockId(x, y + 2, z) == BlockRegistry.AIR) {
                return y + 1;
            }
        }
        return -1;
    }

    /**
     * Builds a fresh 2x3 portal at a cleared, floored spot near (cx, cy, cz)
     * in the given world and returns the block position the traveller should
     * stand on: {x, feetY, z}.
     */
    public static int[] buildDestination(World world, int cx, int cy, int cz) {
        int by = Math.max(6, Math.min(cy, Chunk.HEIGHT - 8));

        // Clear a pocket so lava or rock can't trap the traveller.
        for (int x = cx - 2; x <= cx + 3; x++) {
            for (int y = by - 1; y <= by + 4; y++) {
                for (int z = cz - 1; z <= cz + 1; z++) {
                    world.setBlock(x, y, z, BlockRegistry.AIR);
                }
            }
        }
        // Obsidian standing platform.
        for (int x = cx - 2; x <= cx + 3; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) {
                world.setBlock(x, by - 1, z, BlockRegistry.OBSIDIAN);
            }
        }
        // Frame: side posts and top lintel (bottom is the platform).
        for (int y = by; y <= by + 2; y++) {
            world.setBlock(cx - 1, y, cz, BlockRegistry.OBSIDIAN);
            world.setBlock(cx + 2, y, cz, BlockRegistry.OBSIDIAN);
        }
        for (int x = cx - 1; x <= cx + 2; x++) {
            world.setBlock(x, by + 3, cz, BlockRegistry.OBSIDIAN);
        }
        // Interior portal blocks (2 wide x 3 tall).
        for (int x = cx; x <= cx + 1; x++) {
            for (int y = by; y <= by + 2; y++) {
                world.setBlock(x, y, cz, BlockRegistry.NETHER_PORTAL);
            }
        }
        return new int[]{cx, by, cz};
    }
}
