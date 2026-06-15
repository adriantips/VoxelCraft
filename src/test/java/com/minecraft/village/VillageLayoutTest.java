package com.minecraft.village;

import com.minecraft.world.Biome;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Determinism and filtering of the village layout, isolated from real terrain. */
class VillageLayoutTest {

    /** Flat terrain at a fixed height and a fixed biome. */
    private static TerrainSampler flat(int height, Biome biome) {
        return new TerrainSampler() {
            @Override
            public int height(int x, int z) {
                return height;
            }

            @Override
            public Biome biome(int x, int z) {
                return biome;
            }
        };
    }

    /** Finds a superchunk that holds a village for the given seed (2D scan). */
    private static int[] findVillageSuperchunk(long seed) {
        for (int scx = 0; scx < 40; scx++) {
            for (int scz = 0; scz < 40; scz++) {
                if (Village.superchunkHasVillage(seed, scx, scz)) {
                    return new int[]{scx, scz};
                }
            }
        }
        throw new IllegalStateException("no village superchunk found");
    }

    @Test
    void superchunkTestIsDeterministicAndSelective() {
        long seed = 12345L;
        boolean first = Village.superchunkHasVillage(seed, 3, 7);
        assertEquals(first, Village.superchunkHasVillage(seed, 3, 7), "must be stable");
        int hits = 0;
        int total = 0;
        for (int x = 0; x < 40; x++) {
            for (int z = 0; z < 40; z++) {
                total++;
                if (Village.superchunkHasVillage(seed, x, z)) {
                    hits++;
                }
            }
        }
        // ~1 in 10 superchunks; assert it is selective, not all or nothing.
        assertTrue(hits > total / 40 && hits < total / 3,
                "expected roughly 1/10 of " + total + ", got " + hits);
    }

    @Test
    void computeIsDeterministicForSameSeed() {
        long seed = 999L;
        int[] sc = findVillageSuperchunk(seed);
        TerrainSampler terrain = flat(72, Biome.PLAINS);
        Village a = Village.compute(seed, sc[0], sc[1], terrain);
        Village b = Village.compute(seed, sc[0], sc[1], terrain);
        assertNotNull(a);
        assertNotNull(b);
        assertEquals(a.centerX, b.centerX);
        assertEquals(a.centerZ, b.centerZ);
        assertEquals(a.pieces.size(), b.pieces.size());
        assertEquals(a.villagerSpawns.size(), b.villagerSpawns.size());
    }

    @Test
    void oceanBiomeRejectsVillage() {
        long seed = 999L;
        int[] sc = findVillageSuperchunk(seed);
        assertNull(Village.compute(seed, sc[0], sc[1], flat(72, Biome.OCEAN)));
        assertNotNull(Village.compute(seed, sc[0], sc[1], flat(72, Biome.PLAINS)));
    }

    @Test
    void villageAlwaysHasWellAndVillagers() {
        long seed = 4242L;
        int[] sc = findVillageSuperchunk(seed);
        Village village = Village.compute(seed, sc[0], sc[1], flat(72, Biome.PLAINS));
        assertNotNull(village);
        long wells = village.pieces.stream().filter(p -> p.type == PieceType.WELL).count();
        assertEquals(1, wells, "exactly one well");
        assertTrue(village.villagerSpawns.size() >= 2 && village.villagerSpawns.size() <= 5);
        assertNotNull(village.golemSpawn);
        assertTrue(village.radius > 0);
    }

    @Test
    void desertBiomeUsesSandstoneStyle() {
        long seed = 4242L;
        int[] sc = findVillageSuperchunk(seed);
        Village village = Village.compute(seed, sc[0], sc[1], flat(72, Biome.DESERT));
        assertNotNull(village);
        assertEquals(VillageStyle.DESERT, village.style);
        assertTrue(village.style.flatRoof);
    }

    @Test
    void noPiecesOverlap() {
        long seed = 4242L;
        int[] sc = findVillageSuperchunk(seed);
        Village village = Village.compute(seed, sc[0], sc[1], flat(72, Biome.PLAINS));
        assertNotNull(village);
        for (int i = 0; i < village.pieces.size(); i++) {
            for (int j = i + 1; j < village.pieces.size(); j++) {
                assertFalse(village.pieces.get(i).overlaps(village.pieces.get(j), 0),
                        "pieces " + i + " and " + j + " overlap");
            }
        }
    }
}
