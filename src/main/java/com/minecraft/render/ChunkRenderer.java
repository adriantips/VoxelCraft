package com.minecraft.render;

import com.minecraft.block.Block;
import com.minecraft.texture.TextureAtlas;
import com.minecraft.util.Direction;
import com.minecraft.util.Frustum;
import com.minecraft.util.MathUtil;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.Chunk;
import com.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Owns the GPU meshes for loaded chunks: rebuilds dirty chunks (nearest
 * first, within a per-frame budget) and frees meshes of unloaded chunks.
 * Each chunk gets an opaque mesh and a translucent (water) mesh.
 */
public class ChunkRenderer {

    /** [0] = opaque pass, [1] = translucent pass. */
    private final Map<Long, ChunkMesh[]> meshes = new HashMap<>();

    /** Brightness multiplier per ambient-occlusion level (0 = most occluded). */
    private static final float[] AO = {0.5f, 0.7f, 0.85f, 1.0f};

    private final float[] cornerShade = new float[4];
    private final float[] cornerSky = new float[4];
    private final float[] cornerBlock = new float[4];

    public void update(World world, double px, double pz, int rebuildBudget) {
        // Drop meshes whose chunk was unloaded.
        Iterator<Map.Entry<Long, ChunkMesh[]>> it = meshes.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Long, ChunkMesh[]> entry = it.next();
            long key = entry.getKey();
            int chunkX = (int) (key & 0xFFFFFFFFL);
            int chunkZ = (int) (key >> 32);
            if (world.getChunk(chunkX, chunkZ) == null) {
                entry.getValue()[0].delete();
                entry.getValue()[1].delete();
                it.remove();
            }
        }

        List<Chunk> dirty = new ArrayList<>();
        for (Chunk chunk : world.loadedChunks()) {
            if (chunk.dirty) {
                dirty.add(chunk);
            }
        }
        int centerX = MathUtil.floor(px) >> 4;
        int centerZ = MathUtil.floor(pz) >> 4;
        dirty.sort(Comparator.comparingInt(c -> {
            int dx = c.chunkX - centerX;
            int dz = c.chunkZ - centerZ;
            return dx * dx + dz * dz;
        }));
        for (int i = 0; i < dirty.size() && i < rebuildBudget; i++) {
            rebuild(world, dirty.get(i));
        }
    }

    private void rebuild(World world, Chunk chunk) {
        MeshBuilder opaque = new MeshBuilder();
        MeshBuilder translucent = new MeshBuilder();
        int baseX = chunk.chunkX << 4;
        int baseZ = chunk.chunkZ << 4;
        Direction[] directions = Direction.values();

        for (int y = 0; y < chunk.maxY; y++) {
            for (int z = 0; z < Chunk.WIDTH; z++) {
                for (int x = 0; x < Chunk.WIDTH; x++) {
                    int id = chunk.getBlockId(x, y, z);
                    if (id == BlockRegistry.AIR) {
                        continue;
                    }
                    Block block = BlockRegistry.get(id);
                    if (block.shape != Block.Shape.CUBE) {
                        emitProp(world, opaque, block, baseX + x, y, baseZ + z,
                                chunk.getMetadata(x, y, z));
                        continue;
                    }
                    for (Direction dir : directions) {
                        int nx = x + dir.dx;
                        int ny = y + dir.dy;
                        int nz = z + dir.dz;
                        int neighborId;
                        if (nx >= 0 && nx < Chunk.WIDTH && nz >= 0 && nz < Chunk.WIDTH) {
                            neighborId = chunk.getBlockId(nx, ny, nz);
                        } else {
                            neighborId = world.getBlockId(baseX + nx, ny, baseZ + nz);
                        }
                        if (!shouldDrawFace(block, neighborId)) {
                            continue;
                        }
                        computeFaceLight(world, baseX + x, y, baseZ + z, dir);
                        MeshBuilder target = block.liquid || block.translucent ? translucent : opaque;
                        BlockRenderer.addFace(target, baseX + x, y, baseZ + z, dir, block.tile(dir),
                                cornerShade, cornerSky, cornerBlock);
                    }
                }
            }
        }

        ChunkMesh[] pair = meshes.computeIfAbsent(World.chunkKey(chunk.chunkX, chunk.chunkZ),
                k -> new ChunkMesh[]{new ChunkMesh(), new ChunkMesh()});
        pair[0].upload(opaque);
        pair[1].upload(translucent);
        chunk.dirty = false;
    }

    /**
     * Fills the per-corner shade, sky and block arrays for one face using
     * smooth lighting: each vertex averages the light of the up-to-four
     * blocks touching it in the neighbour plane, and ambient occlusion darkens
     * vertices wedged against solid corners.
     */
    private void computeFaceLight(World world, int wx, int wy, int wz, Direction dir) {
        int nx = wx + dir.dx;
        int ny = wy + dir.dy;
        int nz = wz + dir.dz;
        int normalAxis = dir.dx != 0 ? 0 : (dir.dy != 0 ? 1 : 2);
        int ta = normalAxis == 0 ? 1 : 0;
        int tb = normalAxis == 2 ? 1 : 2;
        float faceShade = BlockRenderer.shade(dir);
        float[] corners = BlockRenderer.corners(dir);

        float baseSky = world.getSkyLight(nx, ny, nz);
        float baseBlock = world.getBlockLight(nx, ny, nz);

        for (int i = 0; i < 4; i++) {
            int signA = corners[i * 3 + ta] == 1f ? 1 : -1;
            int signB = corners[i * 3 + tb] == 1f ? 1 : -1;
            int ax = ta == 0 ? signA : 0;
            int ay = ta == 1 ? signA : 0;
            int az = ta == 2 ? signA : 0;
            int bx = tb == 0 ? signB : 0;
            int by = tb == 1 ? signB : 0;
            int bz = tb == 2 ? signB : 0;

            boolean side1 = world.getBlock(nx + ax, ny + ay, nz + az).opaque;
            boolean side2 = world.getBlock(nx + bx, ny + by, nz + bz).opaque;
            boolean corner = world.getBlock(nx + ax + bx, ny + ay + by, nz + az + bz).opaque;

            int ao = side1 && side2 ? 0 : 3 - bit(side1) - bit(side2) - bit(corner);
            cornerShade[i] = faceShade * AO[ao];

            float skySum = baseSky;
            float blockSum = baseBlock;
            int count = 1;
            if (!side1) {
                skySum += world.getSkyLight(nx + ax, ny + ay, nz + az);
                blockSum += world.getBlockLight(nx + ax, ny + ay, nz + az);
                count++;
            }
            if (!side2) {
                skySum += world.getSkyLight(nx + bx, ny + by, nz + bz);
                blockSum += world.getBlockLight(nx + bx, ny + by, nz + bz);
                count++;
            }
            if (!(side1 && side2) && !corner) {
                skySum += world.getSkyLight(nx + ax + bx, ny + ay + by, nz + az + bz);
                blockSum += world.getBlockLight(nx + ax + bx, ny + ay + by, nz + az + bz);
                count++;
            }
            cornerSky[i] = skySum / count / 15f;
            cornerBlock[i] = blockSum / count / 15f;
        }
    }

    private static int bit(boolean b) {
        return b ? 1 : 0;
    }

    /**
     * Meshes a non-cube prop (redstone dust/torch/button/lever) using uniform
     * light sampled at the block's own cell — these blocks are non-opaque, so
     * the cell carries valid sky/block light and we skip the smooth-light AO
     * the cube path uses.
     */
    private void emitProp(World world, MeshBuilder b, Block block, int wx, int wy, int wz, int meta) {
        float sky = world.getSkyLight(wx, wy, wz) / 15f;
        float blk = world.getBlockLight(wx, wy, wz) / 15f;
        int tile = block.tile(Direction.UP);
        switch (block.shape) {
            case CROP -> addCrop(b, wx, wy, wz,
                    TextureAtlas.TILE_WHEAT_0 + Math.min(meta, 7), sky, blk);
            case BED -> {
                // part bit (4) picks the head (pillow) vs foot blanket top.
                int top = (meta & 4) != 0 ? TextureAtlas.TILE_BED_HEAD : TextureAtlas.TILE_BED_TOP;
                addBoxFaced(b, wx, wy, wz, 0f, 0f, 0f, 1f, 9 / 16f, 1f,
                        top, TextureAtlas.TILE_BED_SIDE, sky, blk);
            }
            case DOOR -> addDoor(b, block, wx, wy, wz, meta, sky, blk);
            case FLAT -> addFlat(b, wx, wy, wz, tile, sky, blk);
            case TORCH -> addBox(b, wx, wy, wz,
                    7 / 16f, 0f, 7 / 16f, 9 / 16f, 10 / 16f, 9 / 16f, tile, sky, blk);
            case BUTTON -> addBox(b, wx, wy, wz,
                    5 / 16f, 0f, 6 / 16f, 11 / 16f, 2 / 16f, 10 / 16f, tile, sky, blk);
            case LEVER -> {
                // Cobble-coloured base plate plus the angled handle (approximated
                // with an upright thin box using the lever tile).
                addBox(b, wx, wy, wz,
                        5 / 16f, 0f, 4 / 16f, 11 / 16f, 3 / 16f, 12 / 16f, tile, sky, blk);
                addBox(b, wx, wy, wz,
                        7 / 16f, 2 / 16f, 7 / 16f, 9 / 16f, 11 / 16f, 9 / 16f, tile, sky, blk);
            }
            default -> {
            }
        }
    }

    /**
     * A wooden door: a 3px-thick full-height panel hinged on one edge of the
     * cell. The facing (meta bits 0-1) chooses the wall; the open state (a
     * distinct block id) swings the panel onto the perpendicular edge. The
     * panel tile differs for the upper (meta bit 4) and lower halves.
     */
    private void addDoor(MeshBuilder b, Block block, int wx, int wy, int wz, int meta,
                         float sky, float blk) {
        int tile = (meta & 4) != 0 ? block.tile(Direction.UP) : block.tile(Direction.DOWN);
        boolean open = block.id == BlockRegistry.WOODEN_DOOR_OPEN;
        float t = 3 / 16f;
        float x0;
        float x1;
        float z0;
        float z1;
        // Closed: panel across the cell on the facing edge. Open: rotated 90°
        // onto the adjacent edge so the doorway clears.
        switch (meta & 3) {
            case 1 -> { // east
                if (open) { x0 = 0; x1 = 1; z0 = 1 - t; z1 = 1; }
                else { x0 = 1 - t; x1 = 1; z0 = 0; z1 = 1; }
            }
            case 2 -> { // south
                if (open) { x0 = 1 - t; x1 = 1; z0 = 0; z1 = 1; }
                else { x0 = 0; x1 = 1; z0 = 1 - t; z1 = 1; }
            }
            case 3 -> { // west
                if (open) { x0 = 0; x1 = 1; z0 = 0; z1 = t; }
                else { x0 = 0; x1 = t; z0 = 0; z1 = 1; }
            }
            default -> { // north
                if (open) { x0 = 0; x1 = t; z0 = 0; z1 = 1; }
                else { x0 = 0; x1 = 1; z0 = 0; z1 = t; }
            }
        }
        addBox(b, wx, wy, wz, x0, 0f, z0, x1, 1f, z1, tile, sky, blk);
    }

    /**
     * Two diagonally-crossed vertical quads (a crop/plant), each drawn on both
     * sides so it shows from every angle. Lit uniformly from the block's cell.
     */
    private void addCrop(MeshBuilder b, int wx, int wy, int wz, int tile, float sky, float blk) {
        float[] uv = TextureAtlas.uv(tile);
        float x0 = wx;
        float x1 = wx + 1;
        float z0 = wz;
        float z1 = wz + 1;
        float y0 = wy;
        float y1 = wy + 1;
        // Quad A: from (x0,z0) to (x1,z1); Quad B: from (x0,z1) to (x1,z0).
        crossQuad(b, x0, z0, x1, z1, y0, y1, uv, sky, blk);
        crossQuad(b, x0, z1, x1, z0, y0, y1, uv, sky, blk);
    }

    private void crossQuad(MeshBuilder b, float ax, float az, float bx, float bz,
                           float y0, float y1, float[] uv, float sky, float blk) {
        // Front and back winding so the plant is visible from both sides.
        float[][] verts = {
                {ax, y0, az, uv[0], uv[3]},
                {bx, y0, bz, uv[2], uv[3]},
                {bx, y1, bz, uv[2], uv[1]},
                {ax, y1, az, uv[0], uv[1]},
        };
        int[] front = {0, 1, 2, 0, 2, 3};
        int[] back = {0, 2, 1, 0, 3, 2};
        for (int i : front) {
            b.vertex(verts[i][0], verts[i][1], verts[i][2], verts[i][3], verts[i][4], 1.0f, sky, blk);
        }
        for (int i : back) {
            b.vertex(verts[i][0], verts[i][1], verts[i][2], verts[i][3], verts[i][4], 1.0f, sky, blk);
        }
    }

    /** A flat horizontal sheet just above the floor (redstone dust carpet). */
    private void addFlat(MeshBuilder b, int wx, int wy, int wz, int tile,
                         float sky, float blk) {
        float[] uv = TextureAtlas.uv(tile);
        float y = wy + 1 / 16f;
        float x0 = wx;
        float x1 = wx + 1;
        float z0 = wz;
        float z1 = wz + 1;
        int[] order = {0, 1, 2, 0, 2, 3};
        float[][] c = {
                {x0, y, z0, uv[0], uv[1]},
                {x1, y, z0, uv[2], uv[1]},
                {x1, y, z1, uv[2], uv[3]},
                {x0, y, z1, uv[0], uv[3]},
        };
        for (int i : order) {
            b.vertex(c[i][0], c[i][1], c[i][2], c[i][3], c[i][4], 1.0f, sky, blk);
        }
    }

    /** Six faces of an axis-aligned sub-box in block-local [0,1] coordinates. */
    private void addBox(MeshBuilder b, int wx, int wy, int wz,
                        float x0, float y0, float z0, float x1, float y1, float z1,
                        int tile, float sky, float blk) {
        float[] uv = TextureAtlas.uv(tile);
        float[] us = {uv[0], uv[2], uv[2], uv[0]};
        float[] vs = {uv[1], uv[1], uv[3], uv[3]};
        int[] order = {0, 1, 2, 0, 2, 3};
        for (Direction dir : Direction.values()) {
            float[] corners = BlockRenderer.corners(dir);
            float shade = BlockRenderer.shade(dir);
            for (int i : order) {
                float ux = corners[i * 3] == 1f ? x1 : x0;
                float uy = corners[i * 3 + 1] == 1f ? y1 : y0;
                float uz = corners[i * 3 + 2] == 1f ? z1 : z0;
                b.vertex(wx + ux, wy + uy, wz + uz, us[i], vs[i], shade, sky, blk);
            }
        }
    }

    /** Axis-aligned sub-box with a distinct tile for the top face vs the sides. */
    private void addBoxFaced(MeshBuilder b, int wx, int wy, int wz,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             int topTile, int sideTile, float sky, float blk) {
        int[] order = {0, 1, 2, 0, 2, 3};
        for (Direction dir : Direction.values()) {
            int tile = dir == Direction.UP ? topTile : sideTile;
            float[] uv = TextureAtlas.uv(tile);
            float[] us = {uv[0], uv[2], uv[2], uv[0]};
            float[] vs = {uv[1], uv[1], uv[3], uv[3]};
            float[] corners = BlockRenderer.corners(dir);
            float shade = BlockRenderer.shade(dir);
            for (int i : order) {
                float ux = corners[i * 3] == 1f ? x1 : x0;
                float uy = corners[i * 3 + 1] == 1f ? y1 : y0;
                float uz = corners[i * 3 + 2] == 1f ? z1 : z0;
                b.vertex(wx + ux, wy + uy, wz + uz, us[i], vs[i], shade, sky, blk);
            }
        }
    }

    private static boolean shouldDrawFace(Block block, int neighborId) {
        Block neighbor = BlockRegistry.get(neighborId);
        if (neighbor.opaque) {
            return false;
        }
        return neighborId != block.id || block.drawSameId;
    }

    public void drawOpaque(Frustum frustum) {
        for (Map.Entry<Long, ChunkMesh[]> entry : meshes.entrySet()) {
            if (inView(frustum, entry.getKey())) {
                entry.getValue()[0].draw();
            }
        }
    }

    public void drawTranslucent(Frustum frustum) {
        for (Map.Entry<Long, ChunkMesh[]> entry : meshes.entrySet()) {
            if (inView(frustum, entry.getKey())) {
                entry.getValue()[1].draw();
            }
        }
    }

    /** True when the chunk's full-height column overlaps the view frustum. */
    private static boolean inView(Frustum frustum, long key) {
        if (frustum == null) {
            return true;
        }
        int chunkX = (int) (key & 0xFFFFFFFFL);
        int chunkZ = (int) (key >> 32);
        float minX = chunkX << 4;
        float minZ = chunkZ << 4;
        return frustum.intersectsAABB(minX, 0f, minZ,
                minX + Chunk.WIDTH, Chunk.HEIGHT, minZ + Chunk.WIDTH);
    }

    public void dispose() {
        for (ChunkMesh[] pair : meshes.values()) {
            pair[0].delete();
            pair[1].delete();
        }
        meshes.clear();
    }
}
