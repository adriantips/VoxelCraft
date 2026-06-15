package com.minecraft.util;

/**
 * Minimal column-major 4x4 float matrix (OpenGL memory layout).
 * Element (row, col) lives at m[col * 4 + row].
 */
public final class Mat4 {

    public final float[] m = new float[16];

    public static Mat4 identity() {
        Mat4 r = new Mat4();
        r.m[0] = r.m[5] = r.m[10] = r.m[15] = 1f;
        return r;
    }

    public static Mat4 perspective(float fovRadians, float aspect, float near, float far) {
        Mat4 r = new Mat4();
        float f = (float) (1.0 / Math.tan(fovRadians / 2.0));
        r.m[0] = f / aspect;
        r.m[5] = f;
        r.m[10] = (far + near) / (near - far);
        r.m[11] = -1f;
        r.m[14] = 2f * far * near / (near - far);
        return r;
    }

    public static Mat4 orthographic(float left, float right, float bottom, float top, float near, float far) {
        Mat4 r = new Mat4();
        r.m[0] = 2f / (right - left);
        r.m[5] = 2f / (top - bottom);
        r.m[10] = -2f / (far - near);
        r.m[12] = -(right + left) / (right - left);
        r.m[13] = -(top + bottom) / (top - bottom);
        r.m[14] = -(far + near) / (far - near);
        r.m[15] = 1f;
        return r;
    }

    public static Mat4 translation(float x, float y, float z) {
        Mat4 r = identity();
        r.m[12] = x;
        r.m[13] = y;
        r.m[14] = z;
        return r;
    }

    public static Mat4 rotationX(float radians) {
        Mat4 r = identity();
        float c = (float) Math.cos(radians);
        float s = (float) Math.sin(radians);
        r.m[5] = c;
        r.m[6] = s;
        r.m[9] = -s;
        r.m[10] = c;
        return r;
    }

    public static Mat4 rotationY(float radians) {
        Mat4 r = identity();
        float c = (float) Math.cos(radians);
        float s = (float) Math.sin(radians);
        r.m[0] = c;
        r.m[2] = -s;
        r.m[8] = s;
        r.m[10] = c;
        return r;
    }

    /** Returns this * other (applies other first, then this). */
    public Mat4 mul(Mat4 other) {
        Mat4 r = new Mat4();
        for (int col = 0; col < 4; col++) {
            for (int row = 0; row < 4; row++) {
                float sum = 0f;
                for (int k = 0; k < 4; k++) {
                    sum += m[k * 4 + row] * other.m[col * 4 + k];
                }
                r.m[col * 4 + row] = sum;
            }
        }
        return r;
    }
}
