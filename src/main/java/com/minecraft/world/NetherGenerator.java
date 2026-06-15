package com.minecraft.world;

import com.minecraft.util.Noise;

import java.util.Random;

/**
 * The Nether: a netherrack cavern capped top and bottom by bedrock, with a
 * rolling floor and ceiling carved from two noise surfaces. Lava pools fill
 * the low ground, glowstone clusters hang from the roof and soul sand patches
 * dot the floor. Deterministic per seed.
 */
public class NetherGenerator implements WorldGenerator {

    public static final int CEILING = 120;
    public static final int LAVA_LEVEL = 31;

    private final long seed;
    private final Noise floorNoise;
    private final Noise roofNoise;

    public NetherGenerator(long seed) {
        this.seed = seed;
        this.floorNoise = new Noise(seed ^ 0x4E657468L);
        this.roofNoise = new Noise(seed ^ 0x6572L);
    }

    @Override
    public void generate(Chunk chunk) {
        int baseX = chunk.chunkX << 4;
        int baseZ = chunk.chunkZ << 4;
        int[] floorH = new int[Chunk.WIDTH * Chunk.WIDTH];
        int[] roofB = new int[Chunk.WIDTH * Chunk.WIDTH];

        for (int x = 0; x < Chunk.WIDTH; x++) {
            for (int z = 0; z < Chunk.WIDTH; z++) {
                int wx = baseX + x;
                int wz = baseZ + z;
                int floor = 26 + (int) ((floorNoise.fbm(wx * 0.035, wz * 0.035, 4) * 0.5 + 0.5) * 42);
                int roof = 86 + (int) ((roofNoise.fbm(wx * 0.04 + 50, wz * 0.04, 4) * 0.5 + 0.5) * 30);
                floorH[z * Chunk.WIDTH + x] = floor;
                roofB[z * Chunk.WIDTH + x] = roof;

                for (int y = 0; y <= CEILING; y++) {
                    int id;
                    if (y == 0 || y == CEILING) {
                        id = BlockRegistry.BEDROCK;
                    } else if (y <= floor || (y >= roof && y < CEILING)) {
                        id = BlockRegistry.NETHERRACK;
                    } else if (y <= LAVA_LEVEL) {
                        id = BlockRegistry.LAVA;
                    } else {
                        id = BlockRegistry.AIR;
                    }
                    chunk.setBlockId(x, y, z, id);
                }
            }
        }

        Random random = new Random(seed ^ (chunk.chunkX * 341873128712L + chunk.chunkZ * 132897987541L));
        decorate(chunk, random, floorH, roofB);
        chunk.generated = true;
        chunk.dirty = true;
    }

    private void decorate(Chunk chunk, Random random, int[] floorH, int[] roofB) {
        // Soul sand patches on exposed floor.
        for (int i = 0; i < 3; i++) {
            int x = random.nextInt(Chunk.WIDTH);
            int z = random.nextInt(Chunk.WIDTH);
            int floor = floorH[z * Chunk.WIDTH + x];
            if (floor > LAVA_LEVEL && chunk.getBlockId(x, floor, z) == BlockRegistry.NETHERRACK
                    && chunk.getBlockId(x, floor + 1, z) == BlockRegistry.AIR) {
                chunk.setBlockId(x, floor, z, BlockRegistry.SOUL_SAND);
            }
        }
        // Glowstone clusters clinging to the ceiling.
        for (int i = 0; i < 2; i++) {
            if (random.nextInt(3) != 0) {
                continue;
            }
            int x = 1 + random.nextInt(Chunk.WIDTH - 2);
            int z = 1 + random.nextInt(Chunk.WIDTH - 2);
            int roof = roofB[z * Chunk.WIDTH + x];
            if (chunk.getBlockId(x, roof - 1, z) != BlockRegistry.AIR) {
                continue;
            }
            int drop = 1 + random.nextInt(2);
            for (int dy = 0; dy < drop; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (random.nextInt(3) == 0) {
                            continue;
                        }
                        int gy = roof - 1 - dy;
                        if (chunk.getBlockId(x + dx, gy, z + dz) == BlockRegistry.AIR) {
                            chunk.setBlockId(x + dx, gy, z + dz, BlockRegistry.GLOWSTONE);
                        }
                    }
                }
            }
        }
    }
}
