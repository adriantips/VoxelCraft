package com.minecraft.world;

import com.minecraft.block.Block;
import com.minecraft.util.Direction;

import java.util.Arrays;

/**
 * Sky and block light, propagated by BFS. Both channels are 0-15.
 *
 * <p>Sky light starts at 15 in open columns and falls to 0 below the first
 * opaque block; it then floods sideways (attenuating by 1 per block) into
 * caves and under overhangs. Block light radiates from emitting blocks
 * (lit furnace, glowstone, lava) the same way. Light never enters opaque
 * blocks, but an opaque emitter still lights its transparent neighbours.
 *
 * <p>Block edits relight incrementally with the classic add/remove flood so
 * placing a torch or breaking a roof updates only the affected region.</p>
 */
public final class LightEngine {

    private static final Direction[] DIRS = Direction.values();

    private final LongQueue addQueue = new LongQueue();
    private final LongQueue removeQueue = new LongQueue();

    /** Full sky + block light for a freshly generated or loaded chunk. */
    public void lightChunk(World world, Chunk chunk) {
        int baseX = chunk.chunkX << 4;
        int baseZ = chunk.chunkZ << 4;

        int regionTop = 1;
        for (int x = 0; x < Chunk.WIDTH; x++) {
            for (int z = 0; z < Chunk.WIDTH; z++) {
                int sky = 15;
                int firstOpaque = 0;
                for (int y = Chunk.HEIGHT - 1; y >= 0; y--) {
                    if (BlockRegistry.get(chunk.getBlockId(x, y, z)).opaque) {
                        sky = 0;
                        if (firstOpaque == 0) {
                            firstOpaque = y;
                        }
                    }
                    chunk.setSkyLight(x, y, z, sky);
                }
                if (firstOpaque > regionTop) {
                    regionTop = firstOpaque;
                }
            }
        }

        for (int y = 0; y < chunk.maxY; y++) {
            for (int z = 0; z < Chunk.WIDTH; z++) {
                for (int x = 0; x < Chunk.WIDTH; x++) {
                    int emission = BlockRegistry.get(chunk.getBlockId(x, y, z)).lightEmission;
                    if (emission > 0) {
                        chunk.setBlockLight(x, y, z, emission);
                    }
                }
            }
        }

        int top = Math.min(Chunk.HEIGHT - 1, regionTop + 2);
        seedRegion(world, baseX, baseZ, top, true);
        flood(world, true);
        seedRegion(world, baseX, baseZ, top, false);
        flood(world, false);

        chunk.lit = true;
        chunk.dirty = true;
    }

    /** Enqueues boundary light in the chunk plus its one-block ring. */
    private void seedRegion(World world, int baseX, int baseZ, int top, boolean sky) {
        for (int x = baseX - 1; x <= baseX + Chunk.WIDTH; x++) {
            for (int z = baseZ - 1; z <= baseZ + Chunk.WIDTH; z++) {
                for (int y = 0; y <= top; y++) {
                    int level = sky ? world.getSkyLight(x, y, z) : world.getBlockLight(x, y, z);
                    if (level <= 1) {
                        continue;
                    }
                    if (hasDarkerNeighbour(world, x, y, z, level, sky)) {
                        addQueue.add(pack(x, y, z));
                    }
                }
            }
        }
    }

    private boolean hasDarkerNeighbour(World world, int x, int y, int z, int level, boolean sky) {
        for (Direction dir : DIRS) {
            int nx = x + dir.dx;
            int ny = y + dir.dy;
            int nz = z + dir.dz;
            if (ny < 0 || ny >= Chunk.HEIGHT) {
                continue;
            }
            if (world.getBlock(nx, ny, nz).opaque) {
                continue;
            }
            int neighbour = sky ? world.getSkyLight(nx, ny, nz) : world.getBlockLight(nx, ny, nz);
            if (neighbour < level - 1) {
                return true;
            }
        }
        return false;
    }

    /** Relights the region around a single block edit. */
    public void onBlockChanged(World world, int x, int y, int z, Block oldBlock, Block newBlock) {
        relightChannel(world, x, y, z, oldBlock, newBlock, false);
        relightChannel(world, x, y, z, oldBlock, newBlock, true);
    }

    private void relightChannel(World world, int x, int y, int z, Block oldBlock, Block newBlock, boolean sky) {
        int oldLevel = sky ? world.getSkyLight(x, y, z) : world.getBlockLight(x, y, z);
        if (oldLevel > 0) {
            setLight(world, x, y, z, 0, sky);
            removeQueue.add(packLevel(x, y, z, oldLevel));
            drainRemoval(world, sky);
        }

        if (!sky && newBlock.lightEmission > 0) {
            setLight(world, x, y, z, newBlock.lightEmission, sky);
            addQueue.add(pack(x, y, z));
        }
        // Re-light from neighbours so a new gap (broken block, removed source)
        // fills back in. Harmless when nothing flows.
        for (Direction dir : DIRS) {
            int ny = y + dir.dy;
            if (ny < 0 || ny >= Chunk.HEIGHT) {
                continue;
            }
            addQueue.add(pack(x + dir.dx, ny, z + dir.dz));
        }
        flood(world, sky);
    }

    /** BFS removal: zero everything fed by the removed light, queue re-sources. */
    private void drainRemoval(World world, boolean sky) {
        while (!removeQueue.isEmpty()) {
            long key = removeQueue.poll();
            int x = unpackX(key);
            int y = unpackY(key);
            int z = unpackZ(key);
            int level = unpackLevel(key);
            for (Direction dir : DIRS) {
                int nx = x + dir.dx;
                int ny = y + dir.dy;
                int nz = z + dir.dz;
                if (ny < 0 || ny >= Chunk.HEIGHT) {
                    continue;
                }
                int neighbour = sky ? world.getSkyLight(nx, ny, nz) : world.getBlockLight(nx, ny, nz);
                if (neighbour == 0) {
                    continue;
                }
                boolean downShaft = sky && dir == Direction.DOWN && level == 15 && neighbour == 15;
                if (neighbour < level || downShaft) {
                    setLight(world, nx, ny, nz, 0, sky);
                    removeQueue.add(packLevel(nx, ny, nz, neighbour));
                } else {
                    addQueue.add(pack(nx, ny, nz));
                }
            }
        }
    }

    /** BFS spread from everything currently in the add queue. */
    private void flood(World world, boolean sky) {
        while (!addQueue.isEmpty()) {
            long key = addQueue.poll();
            int x = unpackX(key);
            int y = unpackY(key);
            int z = unpackZ(key);
            int level = sky ? world.getSkyLight(x, y, z) : world.getBlockLight(x, y, z);
            if (level <= 1) {
                continue;
            }
            for (Direction dir : DIRS) {
                int nx = x + dir.dx;
                int ny = y + dir.dy;
                int nz = z + dir.dz;
                if (ny < 0 || ny >= Chunk.HEIGHT) {
                    continue;
                }
                if (world.getBlock(nx, ny, nz).opaque) {
                    continue;
                }
                int target = level - 1;
                if (sky && dir == Direction.DOWN && level == 15) {
                    target = 15;
                }
                int neighbour = sky ? world.getSkyLight(nx, ny, nz) : world.getBlockLight(nx, ny, nz);
                if (neighbour < target) {
                    setLight(world, nx, ny, nz, target, sky);
                    addQueue.add(pack(nx, ny, nz));
                }
            }
        }
    }

    private void setLight(World world, int x, int y, int z, int level, boolean sky) {
        if (sky) {
            world.setSkyLightAt(x, y, z, level);
        } else {
            world.setBlockLightAt(x, y, z, level);
        }
    }

    // Position packing: x,z in 24 signed bits, y in 9, level in 4 (removal only).
    private static long pack(int x, int y, int z) {
        return (x & 0xFFFFFFL) | ((z & 0xFFFFFFL) << 24) | ((long) (y & 0x1FF) << 48);
    }

    private static long packLevel(int x, int y, int z, int level) {
        return pack(x, y, z) | ((long) (level & 0xF) << 57);
    }

    private static int unpackX(long key) {
        return (int) (key << 40 >> 40);
    }

    private static int unpackZ(long key) {
        return (int) ((key >> 24) << 40 >> 40);
    }

    private static int unpackY(long key) {
        return (int) ((key >> 48) & 0x1FF);
    }

    private static int unpackLevel(long key) {
        return (int) ((key >> 57) & 0xF);
    }

    /** Minimal primitive FIFO so flood fills never box a Long. */
    private static final class LongQueue {
        private long[] data = new long[256];
        private int head;
        private int tail;

        void add(long value) {
            if (tail == data.length) {
                if (head > 0) {
                    System.arraycopy(data, head, data, 0, tail - head);
                    tail -= head;
                    head = 0;
                } else {
                    data = Arrays.copyOf(data, data.length * 2);
                }
            }
            data[tail++] = value;
        }

        boolean isEmpty() {
            return head == tail;
        }

        long poll() {
            return data[head++];
        }
    }
}
