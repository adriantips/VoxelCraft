package com.minecraft.village;

import com.minecraft.world.Biome;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.ChunkGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A pillager outpost: a tall cobblestone watchtower with a fenced platform and
 * a small loot chest, guarded by a few pillagers (one a banner-bearing
 * captain). Placed on the same superchunk grid as villages with an independent
 * seeded hash, and kept at least 48 blocks from any village.
 */
public final class Outpost {

    public static final int TOWER_HEIGHT = 9;
    private static final int TOWER_WIDTH = 4;
    private static final int RARITY = 10;
    private static final int MIN_VILLAGE_DISTANCE = 48;

    public final int superchunkX;
    public final int superchunkZ;
    public final int centerChunkX;
    public final int centerChunkZ;
    public final int centerX;
    public final int baseY;
    public final int centerZ;
    public final List<int[]> pillagerSpawns = new ArrayList<>(); // {x, y, z}
    public int[] chestPos;

    private Outpost(int scx, int scz, int ccx, int ccz, int cx, int by, int cz) {
        this.superchunkX = scx;
        this.superchunkZ = scz;
        this.centerChunkX = ccx;
        this.centerChunkZ = ccz;
        this.centerX = cx;
        this.baseY = by;
        this.centerZ = cz;
    }

    public static boolean superchunkHasOutpost(long seed, int scx, int scz) {
        long hash = seed ^ (scx * 0xA1B2C3D4L) ^ (scz * 0x1F2E3D4CL);
        return Math.floorMod(hash, RARITY) == 0;
    }

    public static Outpost compute(long seed, int scx, int scz, TerrainSampler terrain) {
        if (!superchunkHasOutpost(seed, scx, scz)) {
            return null;
        }
        long hash = seed ^ (scx * 0xA1B2C3D4L) ^ (scz * 0x1F2E3D4CL);
        Random rng = new Random(hash * 0x9E3779B97F4A7C15L ^ (seed + 7));
        int ccx = scx * Village.SUPERCHUNK + rng.nextInt(Village.SUPERCHUNK);
        int ccz = scz * Village.SUPERCHUNK + rng.nextInt(Village.SUPERCHUNK);
        int cx = (ccx << 4) + 8;
        int cz = (ccz << 4) + 8;
        Biome biome = terrain.biome(cx, cz);
        if (biome == Biome.OCEAN) {
            return null;
        }
        int by = terrain.height(cx, cz);
        if (by < ChunkGenerator.SEA_LEVEL) {
            return null;
        }
        // Keep clear of a village sharing this superchunk.
        Village village = Village.compute(seed, scx, scz, terrain);
        if (village != null) {
            int dx = village.centerX - cx;
            int dz = village.centerZ - cz;
            if (dx * dx + dz * dz < MIN_VILLAGE_DISTANCE * MIN_VILLAGE_DISTANCE) {
                return null;
            }
        }
        Outpost outpost = new Outpost(scx, scz, ccx, ccz, cx, by, cz);
        outpost.deriveSpawns(rng, terrain);
        return outpost;
    }

    private void deriveSpawns(Random rng, TerrainSampler terrain) {
        int count = 2 + rng.nextInt(3); // 2..4
        for (int i = 0; i < count; i++) {
            int sx = centerX + rng.nextInt(9) - 4;
            int sz = centerZ + rng.nextInt(9) - 4;
            pillagerSpawns.add(new int[]{sx, terrain.height(sx, sz) + 1, sz});
        }
        chestPos = new int[]{centerX, baseY + TOWER_HEIGHT, centerZ};
    }

    public boolean intersectsChunk(int chunkX, int chunkZ) {
        int cx0 = chunkX << 4;
        int cz0 = chunkZ << 4;
        return centerX - 3 <= cx0 + 15 && centerX + 3 >= cx0
                && centerZ - 3 <= cz0 + 15 && centerZ + 3 >= cz0;
    }

    /** Stamps the tower, platform, railing and chest into a chunk-clipping sink. */
    public void populate(BlockSink sink) {
        int x0 = centerX - TOWER_WIDTH / 2;
        int z0 = centerZ - TOWER_WIDTH / 2;
        int x1 = x0 + TOWER_WIDTH - 1;
        int z1 = z0 + TOWER_WIDTH - 1;
        // Foundation + hollow tower.
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = baseY - 3; y < baseY; y++) {
                    sink.set(x, y, z, BlockRegistry.COBBLESTONE);
                }
                for (int y = baseY; y <= baseY + TOWER_HEIGHT; y++) {
                    sink.set(x, y, z, BlockRegistry.AIR);
                }
            }
        }
        int top = baseY + TOWER_HEIGHT;
        for (int y = baseY; y < top; y++) {
            for (int x = x0; x <= x1; x++) {
                sink.set(x, y, z0, BlockRegistry.COBBLESTONE);
                sink.set(x, y, z1, BlockRegistry.COBBLESTONE);
            }
            for (int z = z0; z <= z1; z++) {
                sink.set(x0, y, z, BlockRegistry.COBBLESTONE);
                sink.set(x1, y, z, BlockRegistry.COBBLESTONE);
            }
        }
        // Wooden platform + fence railing at the top.
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                sink.set(x, top, z, BlockRegistry.PLANKS);
            }
        }
        for (int x = x0; x <= x1; x++) {
            sink.set(x, top + 1, z0, BlockRegistry.FENCE);
            sink.set(x, top + 1, z1, BlockRegistry.FENCE);
        }
        for (int z = z0; z <= z1; z++) {
            sink.set(x0, top + 1, z, BlockRegistry.FENCE);
            sink.set(x1, top + 1, z, BlockRegistry.FENCE);
        }
        // Interior ladder up one corner and a loot chest on the platform.
        for (int y = baseY; y <= top; y++) {
            sink.set(x0 + 1, y, z0 + 1, BlockRegistry.LADDER);
        }
        sink.set(centerX, top, centerZ, BlockRegistry.CHEST);
    }
}
