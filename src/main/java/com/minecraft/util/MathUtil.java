package com.minecraft.util;

public final class MathUtil {

    private MathUtil() {
    }

    /** Floor that is correct for negative values, unlike a plain int cast. */
    public static int floor(double v) {
        int i = (int) v;
        return v < i ? i - 1 : i;
    }

    public static double clamp(double v, double min, double max) {
        return v < min ? min : Math.min(v, max);
    }

    public static float clamp(float v, float min, float max) {
        return v < min ? min : Math.min(v, max);
    }

    public static int clamp(int v, int min, int max) {
        return v < min ? min : Math.min(v, max);
    }

    public static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** Wraps an angle to (-pi, pi]. */
    public static float wrapAngle(float angle) {
        float twoPi = (float) (Math.PI * 2);
        angle %= twoPi;
        if (angle <= -Math.PI) angle += twoPi;
        if (angle > Math.PI) angle -= twoPi;
        return angle;
    }

    /** Interpolates between two angles along the shortest arc. */
    public static float lerpAngle(float a, float b, float t) {
        return a + wrapAngle(b - a) * t;
    }

    /** Moves an angle toward a target by at most {@code step}, shortest arc. */
    public static float approachAngle(float current, float target, float step) {
        float delta = wrapAngle(target - current);
        return current + clamp(delta, -step, step);
    }
}
