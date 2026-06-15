package com.minecraft.render;

import java.util.Arrays;

/**
 * Growable float buffer for chunk vertex data.
 * Layout per vertex: x, y, z, u, v, shade, sky, block (8 floats). sky and
 * block are 0-1 light levels combined with the day factor in the shader.
 */
public class MeshBuilder {

    public static final int FLOATS_PER_VERTEX = 8;

    private float[] data = new float[8192];
    private int size = 0;

    public void vertex(float x, float y, float z, float u, float v, float shade, float sky, float block) {
        if (size + FLOATS_PER_VERTEX > data.length) {
            data = Arrays.copyOf(data, data.length + data.length / 2);
        }
        data[size++] = x;
        data[size++] = y;
        data[size++] = z;
        data[size++] = u;
        data[size++] = v;
        data[size++] = shade;
        data[size++] = sky;
        data[size++] = block;
    }

    public float[] data() {
        return data;
    }

    public int floatCount() {
        return size;
    }

    public int vertexCount() {
        return size / FLOATS_PER_VERTEX;
    }
}
