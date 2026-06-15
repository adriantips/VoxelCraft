package com.minecraft.village;

import com.minecraft.util.BlockPos;
import com.minecraft.util.Direction;
import com.minecraft.world.Biome;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.ChunkGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A deterministic village layout for one 32×32-chunk superchunk. Computed from
 * the world seed alone (via a {@link TerrainSampler}) so every chunk the village
 * overlaps can stamp its own portion independently and identically. Holds both
 * the block plan ({@link #populate}) and the entity/feature metadata the world
 * needs to spawn villagers, a golem and loot.
 */
public final class Village {

    /** Superchunk edge length in chunks. */
    public static final int SUPERCHUNK = 32;
    /** One in this many superchunks contains a village. */
    public static final int RARITY = 10;
    private static final int ARM_LENGTH = 16;
    private static final int PATH_GAP = 2;

    public final int superchunkX;
    public final int superchunkZ;
    public final int centerChunkX;
    public final int centerChunkZ;
    public final int centerX;
    public final int centerY;
    public final int centerZ;
    public final VillageStyle style;
    public final Biome biome;

    public final List<VillagePiece> pieces = new ArrayList<>();
    public final List<int[]> pathBlocks = new ArrayList<>();   // {x, y, z}
    public final List<int[]> villagerSpawns = new ArrayList<>(); // {x, y, z}
    public final List<BlockPos> beds = new ArrayList<>();
    public final List<int[]> workstations = new ArrayList<>();  // {x, y, z, blockId}
    public int[] golemSpawn;
    public int[] chestPos;                                       // {x, y, z} or null
    public final List<int[]> chestLoot = new ArrayList<>();      // {id, count}

    public int minX;
    public int minZ;
    public int maxX;
    public int maxZ;
    public int radius;

    private Village(int scx, int scz, int ccx, int ccz, int cx, int cy, int cz,
                    Biome biome, VillageStyle style) {
        this.superchunkX = scx;
        this.superchunkZ = scz;
        this.centerChunkX = ccx;
        this.centerChunkZ = ccz;
        this.centerX = cx;
        this.centerY = cy;
        this.centerZ = cz;
        this.biome = biome;
        this.style = style;
    }

    /** Seeded test: does this superchunk hold a village? (Biome-independent.) */
    public static boolean superchunkHasVillage(long seed, int scx, int scz) {
        long hash = seed ^ (scx * 341873128712L) ^ (scz * 132897987541L);
        return Math.floorMod(hash, RARITY) == 0;
    }

    /**
     * Computes the village for a superchunk, or null if none generates there
     * (failed seed test or unsuitable centre biome).
     */
    public static Village compute(long seed, int scx, int scz, TerrainSampler terrain) {
        if (!superchunkHasVillage(seed, scx, scz)) {
            return null;
        }
        long hash = seed ^ (scx * 341873128712L) ^ (scz * 132897987541L);
        Random rng = new Random(hash * 0x9E3779B97F4A7C15L ^ seed);

        int ccx = scx * SUPERCHUNK + rng.nextInt(SUPERCHUNK);
        int ccz = scz * SUPERCHUNK + rng.nextInt(SUPERCHUNK);
        int cx = (ccx << 4) + 8;
        int cz = (ccz << 4) + 8;
        Biome biome = terrain.biome(cx, cz);
        if (!biome.allowsVillages()) {
            return null;
        }
        int cy = terrain.height(cx, cz);
        if (cy < ChunkGenerator.SEA_LEVEL) {
            return null;
        }

        Village village = new Village(scx, scz, ccx, ccz, cx, cy, cz, biome,
                VillageStyle.forBiome(biome));
        village.layout(rng, terrain);
        return village;
    }

    private void layout(Random rng, TerrainSampler terrain) {
        // Well at the centre, then a piece-lined path arm in each direction.
        pieces.add(new VillagePiece(PieceType.WELL, centerX - 2, centerZ - 2, centerY, Direction.NORTH));
        Direction[] arms = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (Direction arm : arms) {
            int dist = 6;
            while (dist <= ARM_LENGTH) {
                PieceType type = pickType(rng);
                if (type != null) {
                    VillagePiece piece = placePiece(type, arm, dist, rng, terrain);
                    if (piece != null && fits(piece)) {
                        pieces.add(piece);
                    }
                }
                dist += 6 + rng.nextInt(5); // 6..10
            }
        }
        computePaths(terrain);
        deriveFeatures(rng, terrain);
        computeBounds();
    }

    /** Weighted piece pick (15% returns null = skip). */
    private static PieceType pickType(Random rng) {
        int r = rng.nextInt(100);
        if (r < 40) return PieceType.HOUSE_SMALL;
        if (r < 50) return PieceType.HOUSE_LARGE;
        if (r < 70) return PieceType.FARM;
        if (r < 75) return PieceType.BLACKSMITH;
        if (r < 80) return PieceType.LIBRARY;
        if (r < 85) return PieceType.CHURCH;
        return null; // 15% skip
    }

    /** Positions a piece beside the path arm with its door facing the path. */
    private VillagePiece placePiece(PieceType type, Direction arm, int dist,
                                    Random rng, TerrainSampler terrain) {
        int ax = centerX + arm.dx * dist;
        int az = centerZ + arm.dz * dist;
        int side = rng.nextBoolean() ? 1 : -1;
        int minX;
        int minZ;
        Direction facing;
        if (arm.dx == 0) {
            // North/South arm runs along Z; place to the +/-X side.
            if (side > 0) {
                minX = centerX + PATH_GAP;
                facing = Direction.WEST;
            } else {
                minX = centerX - PATH_GAP - type.width + 1;
                facing = Direction.EAST;
            }
            minZ = az - type.depth / 2;
        } else {
            // East/West arm runs along X; place to the +/-Z side.
            if (side > 0) {
                minZ = centerZ + PATH_GAP;
                facing = Direction.NORTH;
            } else {
                minZ = centerZ - PATH_GAP - type.depth + 1;
                facing = Direction.SOUTH;
            }
            minX = ax - type.width / 2;
        }
        int floorY = terrain.height(minX + type.width / 2, minZ + type.depth / 2);
        if (floorY < ChunkGenerator.SEA_LEVEL) {
            return null; // don't drop a building into water
        }
        return new VillagePiece(type, minX, minZ, floorY, facing);
    }

    private boolean fits(VillagePiece piece) {
        for (VillagePiece other : pieces) {
            if (piece.overlaps(other, 1)) {
                return false;
            }
        }
        return true;
    }

    /** Lays the four 2-wide arms plus a short branch to each piece's door. */
    private void computePaths(TerrainSampler terrain) {
        Direction[] arms = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (Direction arm : arms) {
            for (int d = 3; d <= ARM_LENGTH; d++) {
                int x = centerX + arm.dx * d;
                int z = centerZ + arm.dz * d;
                // Second lane offset perpendicular to the arm.
                int px = x + (arm.dx == 0 ? 1 : 0);
                int pz = z + (arm.dz == 0 ? 1 : 0);
                addPath(x, z, terrain);
                addPath(px, pz, terrain);
            }
        }
        for (VillagePiece piece : pieces) {
            if (piece.type == PieceType.WELL) {
                continue;
            }
            BlockPos door = piece.doorPos();
            for (int k = 1; k <= PATH_GAP + 1; k++) {
                int x = door.x() + piece.facing.dx * k;
                int z = door.z() + piece.facing.dz * k;
                addPath(x, z, terrain);
                addPath(x + (piece.facing.dx == 0 ? 1 : 0),
                        z + (piece.facing.dz == 0 ? 1 : 0), terrain);
            }
        }
    }

    private void addPath(int x, int z, TerrainSampler terrain) {
        pathBlocks.add(new int[]{x, terrain.height(x, z), z});
    }

    /** Builds villager spawns, golem spawn, beds, workstations and loot. */
    private void deriveFeatures(Random rng, TerrainSampler terrain) {
        int villagers = 2 + rng.nextInt(4); // 2..5
        for (int i = 0; i < villagers; i++) {
            int vx = centerX + rng.nextInt(9) - 4;
            int vz = centerZ + rng.nextInt(9) - 4;
            villagerSpawns.add(new int[]{vx, terrain.height(vx, vz) + 1, vz});
        }
        golemSpawn = new int[]{centerX + 3, terrain.height(centerX + 3, centerZ) + 1, centerZ};

        for (VillagePiece piece : pieces) {
            beds.addAll(VillagePieces.beds(piece));
            workstations.addAll(VillagePieces.workstations(piece));
            int[] chest = VillagePieces.chest(piece);
            if (chest != null) {
                chestPos = chest;
            }
        }
        if (chestPos != null) {
            chestLoot.addAll(BlacksmithLoot.roll(rng));
        }
    }

    private void computeBounds() {
        minX = centerX - ARM_LENGTH;
        minZ = centerZ - ARM_LENGTH;
        maxX = centerX + ARM_LENGTH;
        maxZ = centerZ + ARM_LENGTH;
        for (VillagePiece piece : pieces) {
            minX = Math.min(minX, piece.minX);
            minZ = Math.min(minZ, piece.minZ);
            maxX = Math.max(maxX, piece.maxX());
            maxZ = Math.max(maxZ, piece.maxZ());
        }
        int rx = Math.max(maxX - centerX, centerX - minX);
        int rz = Math.max(maxZ - centerZ, centerZ - minZ);
        radius = Math.max(rx, rz) + 2;
    }

    /** True if any of this village touches the given chunk column (with margin). */
    public boolean intersectsChunk(int chunkX, int chunkZ) {
        int cx0 = chunkX << 4;
        int cz0 = chunkZ << 4;
        return minX - 1 <= cx0 + 15 && maxX + 1 >= cx0
                && minZ - 1 <= cz0 + 15 && maxZ + 1 >= cz0;
    }

    /** Stamps every piece and path block into a (chunk-clipping) sink. */
    public void populate(BlockSink sink) {
        long base = ((long) centerX << 20) ^ centerZ ^ (long) style.ordinal();
        int i = 0;
        for (VillagePiece piece : pieces) {
            VillagePieces.build(sink, piece, style, new Random(base + (i++) * 31L));
        }
        for (int[] p : pathBlocks) {
            // Don't carve a path through a piece's footprint.
            if (insideAnyPiece(p[0], p[2])) {
                continue;
            }
            sink.set(p[0], p[1], p[2], BlockRegistry.DIRT_PATH);
            sink.set(p[0], p[1] + 1, p[2], BlockRegistry.AIR);
            sink.set(p[0], p[1] + 2, p[2], BlockRegistry.AIR);
        }
    }

    private boolean insideAnyPiece(int x, int z) {
        for (VillagePiece piece : pieces) {
            if (x >= piece.minX && x <= piece.maxX() && z >= piece.minZ && z <= piece.maxZ()) {
                return true;
            }
        }
        return false;
    }
}
