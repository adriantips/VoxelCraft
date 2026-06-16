package com.minecraft.mod;

import com.minecraft.util.Mat4;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * A small model-matrix stack handed to a mod's {@link EntityRenderer}. It wraps
 * the game's {@link Mat4} so mods can position and orient their entity geometry
 * without reaching into renderer internals. {@link #push}/{@link #pop} save and
 * restore the current transform.
 */
public final class MatrixStack {

    private final Deque<Mat4> stack = new ArrayDeque<>();
    private Mat4 current;

    public MatrixStack() {
        this(Mat4.identity());
    }

    public MatrixStack(Mat4 base) {
        this.current = base;
    }

    /** The current model transform (this * accumulated transforms). */
    public Mat4 peek() {
        return current;
    }

    public void push() {
        stack.push(copy(current));
    }

    public void pop() {
        if (!stack.isEmpty()) {
            current = stack.pop();
        }
    }

    public void translate(float x, float y, float z) {
        current = current.mul(Mat4.translation(x, y, z));
    }

    public void rotateX(float radians) {
        current = current.mul(Mat4.rotationX(radians));
    }

    public void rotateY(float radians) {
        current = current.mul(Mat4.rotationY(radians));
    }

    public void scale(float x, float y, float z) {
        Mat4 s = Mat4.identity();
        s.m[0] = x;
        s.m[5] = y;
        s.m[10] = z;
        current = current.mul(s);
    }

    private static Mat4 copy(Mat4 src) {
        Mat4 r = new Mat4();
        System.arraycopy(src.m, 0, r.m, 0, 16);
        return r;
    }
}
