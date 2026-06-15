package com.minecraft.world;

import com.minecraft.util.Noise;

/**
 * The End: a single end-stone island floating in the void around the origin,
 * its edge ragged with noise and its body thickest at the centre. Obsidian
 * pillars and the Ender Dragon are not generated yet. Deterministic per seed.
 */
public class EndGenerator implements WorldGenerator {

    public static final int CENTRE_Y = 62;

    private final Noise edgeNoise;

    public EndGenerator(long seed) {
        this.edgeNoise = new Noise(seed ^ 0x456E64L);
    }

    @Override
    public void generate(Chunk chunk) {
        int baseX = chunk.chunkX << 4;
        int baseZ = chunk.chunkZ << 4;

        for (int x = 0; x < Chunk.WIDTH; x++) {
            for (int z = 0; z < Chunk.WIDTH; z++) {
                int wx = baseX + x;
                int wz = baseZ + z;
                double dist = Math.sqrt((double) wx * wx + (double) wz * wz);
                double radius = 60 + edgeNoise.fbm(wx * 0.05, wz * 0.05, 3) * 16;
                if (dist >= radius) {
                    continue; // void
                }
                double core = 1.0 - dist / radius;
                int top = CENTRE_Y + (int) (core * 10);
                int bottom = CENTRE_Y - 4 - (int) (core * 12);
                for (int y = bottom; y <= top; y++) {
                    if (y >= 0 && y < Chunk.HEIGHT) {
                        chunk.setBlockId(x, y, z, BlockRegistry.END_STONE);
                    }
                }
            }
        }
        chunk.generated = true;
        chunk.dirty = true;
    }
}
