package com.minecraft.world;

import com.minecraft.util.MathUtil;
import com.minecraft.util.Noise;
import com.minecraft.village.BlockSink;
import com.minecraft.village.Outpost;
import com.minecraft.village.TerrainSampler;
import com.minecraft.village.Village;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Heightmap terrain: rolling hills, oceans with beaches, ore veins and oak
 * trees. Deterministic per seed. Trees keep at least two blocks from the
 * chunk border so a chunk never writes outside itself. Villages are stamped in
 * a final pass: each chunk computes the (seeded) villages of its neighbouring
 * superchunks and writes only the portions that fall within its own column.
 */
public class ChunkGenerator implements WorldGenerator, TerrainSampler {

    public static final int SEA_LEVEL = 62;

    private final long seed;
    private final Noise continentNoise;
    private final Noise hillNoise;
    private final Noise temperatureNoise;

    public ChunkGenerator(long seed) {
        this.seed = seed;
        this.continentNoise = new Noise(seed);
        this.hillNoise = new Noise(seed ^ 0x5DEECE66DL);
        this.temperatureNoise = new Noise(seed ^ 0x1234567L);
    }

    public int height(int x, int z) {
        double continent = continentNoise.fbm(x * 0.004, z * 0.004, 4) * 28;
        double hills = hillNoise.fbm(x * 0.02, z * 0.02, 3) * 8;
        return MathUtil.clamp(64 + (int) Math.round(continent + hills), 4, 250);
    }

    /**
     * Coarse biome at a column, from height and a low-frequency temperature
     * field. Underwater columns are OCEAN; high ground is MOUNTAINS; otherwise
     * temperature picks desert through snowy. Terrain blocks are unchanged —
     * this only steers decoration and village placement/style.
     */
    public Biome biomeAt(int x, int z) {
        int h = height(x, z);
        if (h < SEA_LEVEL) {
            return Biome.OCEAN;
        }
        if (h > SEA_LEVEL + 34) {
            return Biome.MOUNTAINS;
        }
        double t = temperatureNoise.fbm(x * 0.0025, z * 0.0025, 2);
        if (t > 0.42) {
            return Biome.DESERT;
        }
        if (t > 0.18) {
            return Biome.SAVANNA;
        }
        if (t < -0.42) {
            return Biome.SNOWY;
        }
        if (t < -0.18) {
            return Biome.TAIGA;
        }
        return Biome.PLAINS;
    }

    public void generate(Chunk chunk) {
        int baseX = chunk.chunkX << 4;
        int baseZ = chunk.chunkZ << 4;

        int[] heights = new int[Chunk.WIDTH * Chunk.WIDTH];
        for (int x = 0; x < Chunk.WIDTH; x++) {
            for (int z = 0; z < Chunk.WIDTH; z++) {
                heights[z * Chunk.WIDTH + x] = height(baseX + x, baseZ + z);
            }
        }

        for (int x = 0; x < Chunk.WIDTH; x++) {
            for (int z = 0; z < Chunk.WIDTH; z++) {
                int h = heights[z * Chunk.WIDTH + x];
                int top;
                int under;
                if (h >= SEA_LEVEL + 2) {
                    top = BlockRegistry.GRASS;
                    under = BlockRegistry.DIRT;
                } else if (h >= SEA_LEVEL - 4) {
                    top = BlockRegistry.SAND;
                    under = BlockRegistry.SAND;
                } else {
                    top = BlockRegistry.GRAVEL;
                    under = BlockRegistry.DIRT;
                }
                int columnTop = Math.max(h, SEA_LEVEL);
                for (int y = 0; y <= columnTop; y++) {
                    int id;
                    if (y == 0) {
                        id = BlockRegistry.BEDROCK;
                    } else if (y <= h - 4) {
                        id = BlockRegistry.STONE;
                    } else if (y < h) {
                        id = under;
                    } else if (y == h) {
                        id = top;
                    } else {
                        id = BlockRegistry.WATER;
                    }
                    chunk.setBlockId(x, y, z, id);
                }
            }
        }

        Random random = new Random(chunkSeed(chunk.chunkX, chunk.chunkZ));
        generateOres(chunk, random);
        generateTrees(chunk, heights, random);
        populateVillages(chunk);
        populateOutposts(chunk);

        chunk.generated = true;
        chunk.dirty = true;
    }

    // ---- villages -------------------------------------------------------

    @Override
    public Biome biome(int x, int z) {
        return biomeAt(x, z);
    }

    private final Map<Long, Village> villageCache = new HashMap<>();

    @Override
    public Village villageCenteredAt(int chunkX, int chunkZ) {
        int scx = Math.floorDiv(chunkX, Village.SUPERCHUNK);
        int scz = Math.floorDiv(chunkZ, Village.SUPERCHUNK);
        Village village = villageForSuperchunk(scx, scz);
        if (village != null && village.centerChunkX == chunkX && village.centerChunkZ == chunkZ) {
            return village;
        }
        return null;
    }

    /** The (cached) village for a superchunk, or null when none generates there. */
    public Village villageForSuperchunk(int scx, int scz) {
        long key = (scx & 0xFFFFFFFFL) | ((long) scz << 32);
        if (!villageCache.containsKey(key)) {
            villageCache.put(key, Village.compute(seed, scx, scz, this));
        }
        return villageCache.get(key);
    }

    /** Stamps any village overlapping this chunk, clipping writes to it. */
    private void populateVillages(Chunk chunk) {
        int scx = Math.floorDiv(chunk.chunkX, Village.SUPERCHUNK);
        int scz = Math.floorDiv(chunk.chunkZ, Village.SUPERCHUNK);
        ChunkSink sink = new ChunkSink(chunk);
        for (int dsx = -1; dsx <= 1; dsx++) {
            for (int dsz = -1; dsz <= 1; dsz++) {
                Village village = villageForSuperchunk(scx + dsx, scz + dsz);
                if (village != null && village.intersectsChunk(chunk.chunkX, chunk.chunkZ)) {
                    village.populate(sink);
                }
            }
        }
    }

    private final Map<Long, Outpost> outpostCache = new HashMap<>();

    public Outpost outpostForSuperchunk(int scx, int scz) {
        long key = (scx & 0xFFFFFFFFL) | ((long) scz << 32);
        if (!outpostCache.containsKey(key)) {
            outpostCache.put(key, Outpost.compute(seed, scx, scz, this));
        }
        return outpostCache.get(key);
    }

    @Override
    public Outpost outpostCenteredAt(int chunkX, int chunkZ) {
        int scx = Math.floorDiv(chunkX, Village.SUPERCHUNK);
        int scz = Math.floorDiv(chunkZ, Village.SUPERCHUNK);
        Outpost outpost = outpostForSuperchunk(scx, scz);
        if (outpost != null && outpost.centerChunkX == chunkX && outpost.centerChunkZ == chunkZ) {
            return outpost;
        }
        return null;
    }

    /** Stamps any outpost overlapping this chunk, clipping writes to it. */
    private void populateOutposts(Chunk chunk) {
        int scx = Math.floorDiv(chunk.chunkX, Village.SUPERCHUNK);
        int scz = Math.floorDiv(chunk.chunkZ, Village.SUPERCHUNK);
        ChunkSink sink = new ChunkSink(chunk);
        for (int dsx = -1; dsx <= 1; dsx++) {
            for (int dsz = -1; dsz <= 1; dsz++) {
                Outpost outpost = outpostForSuperchunk(scx + dsx, scz + dsz);
                if (outpost != null && outpost.intersectsChunk(chunk.chunkX, chunk.chunkZ)) {
                    outpost.populate(sink);
                }
            }
        }
    }

    /** Block sink that writes only within one chunk's column. */
    private static final class ChunkSink implements BlockSink {
        private final Chunk chunk;
        private final int baseX;
        private final int baseZ;

        ChunkSink(Chunk chunk) {
            this.chunk = chunk;
            this.baseX = chunk.chunkX << 4;
            this.baseZ = chunk.chunkZ << 4;
        }

        @Override
        public void set(int x, int y, int z, int blockId) {
            if (y < 0 || y >= Chunk.HEIGHT) {
                return;
            }
            int lx = x - baseX;
            int lz = z - baseZ;
            if (lx < 0 || lx > 15 || lz < 0 || lz > 15) {
                return;
            }
            chunk.setBlockId(lx, y, lz, blockId);
        }
    }

    private long chunkSeed(int chunkX, int chunkZ) {
        return seed ^ (chunkX * 341873128712L + chunkZ * 132897987541L);
    }

    private void generateOres(Chunk chunk, Random random) {
        placeVeins(chunk, random, BlockRegistry.COAL_ORE, 18, 8, 128, 14);
        placeVeins(chunk, random, BlockRegistry.IRON_ORE, 12, 4, 72, 10);
        placeVeins(chunk, random, BlockRegistry.GOLD_ORE, 5, 4, 36, 9);
        placeVeins(chunk, random, BlockRegistry.REDSTONE_ORE, 9, 4, 20, 10);
        placeVeins(chunk, random, BlockRegistry.DIAMOND_ORE, 3, 4, 18, 9);
    }

    private void placeVeins(Chunk chunk, Random random, int ore, int count, int minY, int maxY, int size) {
        for (int i = 0; i < count; i++) {
            int x = random.nextInt(Chunk.WIDTH);
            int z = random.nextInt(Chunk.WIDTH);
            int y = minY + random.nextInt(maxY - minY);
            for (int s = 0; s < size; s++) {
                if (chunk.getBlockId(x, y, z) == BlockRegistry.STONE) {
                    chunk.setBlockId(x, y, z, ore);
                }
                x += random.nextInt(3) - 1;
                y += random.nextInt(3) - 1;
                z += random.nextInt(3) - 1;
            }
        }
    }

    private void generateTrees(Chunk chunk, int[] heights, Random random) {
        int trees = random.nextInt(4);
        for (int i = 0; i < trees; i++) {
            int x = 2 + random.nextInt(12);
            int z = 2 + random.nextInt(12);
            int ground = heights[z * Chunk.WIDTH + x];
            if (chunk.getBlockId(x, ground, z) != BlockRegistry.GRASS) {
                continue;
            }
            int trunkHeight = 4 + random.nextInt(3);
            int trunkTop = ground + trunkHeight;
            if (trunkTop + 2 >= Chunk.HEIGHT) {
                continue;
            }
            for (int ly = trunkTop - 2; ly <= trunkTop + 1; ly++) {
                int radius = ly <= trunkTop - 1 ? 2 : 1;
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        boolean corner = Math.abs(dx) == radius && Math.abs(dz) == radius;
                        if (corner && random.nextBoolean()) {
                            continue;
                        }
                        if (chunk.getBlockId(x + dx, ly, z + dz) == BlockRegistry.AIR) {
                            chunk.setBlockId(x + dx, ly, z + dz, BlockRegistry.LEAVES);
                        }
                    }
                }
            }
            chunk.setBlockId(x, ground, z, BlockRegistry.DIRT);
            for (int ty = ground + 1; ty <= trunkTop; ty++) {
                chunk.setBlockId(x, ty, z, BlockRegistry.LOG);
            }
        }
    }
}
