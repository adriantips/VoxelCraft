package com.minecraft.render;

import com.minecraft.texture.TextureAtlas;
import com.minecraft.util.Direction;

/** Per-face geometry: corner tables, UVs and directional shading. */
public final class BlockRenderer {

    /**
     * Four corners per face, ordered so corners 0 and 1 are the visual top
     * edge of side faces (keeps grass strips upright). Indexed by
     * Direction.ordinal().
     */
    private static final float[][] FACE_CORNERS = {
            // UP
            {0, 1, 0, 1, 1, 0, 1, 1, 1, 0, 1, 1},
            // DOWN
            {0, 0, 1, 1, 0, 1, 1, 0, 0, 0, 0, 0},
            // NORTH (z = 0)
            {1, 1, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0},
            // SOUTH (z = 1)
            {0, 1, 1, 1, 1, 1, 1, 0, 1, 0, 0, 1},
            // WEST (x = 0)
            {0, 1, 0, 0, 1, 1, 0, 0, 1, 0, 0, 0},
            // EAST (x = 1)
            {1, 1, 1, 1, 1, 0, 1, 0, 0, 1, 0, 1},
    };

    private static final float[] FACE_SHADE = {1.0f, 0.5f, 0.8f, 0.8f, 0.6f, 0.6f};

    private BlockRenderer() {
    }

    public static float shade(Direction face) {
        return FACE_SHADE[face.ordinal()];
    }

    /** Corner positions of one face: four (x, y, z) triples, in winding order. */
    public static float[] corners(Direction face) {
        return FACE_CORNERS[face.ordinal()];
    }

    /**
     * Emits two triangles for one block face at world position (x, y, z).
     * The per-corner shade already folds in ambient occlusion; sky and block
     * are 0-1 smooth light levels combined with the day factor in the shader.
     */
    public static void addFace(MeshBuilder builder, int x, int y, int z, Direction face, int tile,
                               float[] cornerShade, float[] cornerSky, float[] cornerBlock) {
        float[] corners = FACE_CORNERS[face.ordinal()];
        float[] uv = TextureAtlas.uv(tile);

        // Corner UVs: 0=(u0,v0) 1=(u1,v0) 2=(u1,v1) 3=(u0,v1).
        float[] us = {uv[0], uv[2], uv[2], uv[0]};
        float[] vs = {uv[1], uv[1], uv[3], uv[3]};

        // Split the quad along the brighter diagonal so smooth lighting does
        // not crease across the seam (the classic anisotropy fix).
        int[] triangleOrder = cornerShade[0] + cornerShade[2] < cornerShade[1] + cornerShade[3]
                ? new int[]{1, 2, 3, 1, 3, 0}
                : new int[]{0, 1, 2, 0, 2, 3};
        for (int i : triangleOrder) {
            builder.vertex(
                    x + corners[i * 3],
                    y + corners[i * 3 + 1],
                    z + corners[i * 3 + 2],
                    us[i], vs[i], cornerShade[i], cornerSky[i], cornerBlock[i]);
        }
    }
}
