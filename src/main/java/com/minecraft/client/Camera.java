package com.minecraft.client;

import com.minecraft.util.Mat4;

/**
 * First-person camera. Yaw 0 looks toward -Z; positive yaw turns right;
 * positive pitch looks down. Angles in radians.
 */
public class Camera {

    public double x, y, z;
    public float yaw, pitch;

    public void set(double x, double y, double z, float yaw, float pitch) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public Mat4 viewMatrix() {
        return Mat4.rotationX(pitch)
                .mul(Mat4.rotationY(yaw))
                .mul(Mat4.translation((float) -x, (float) -y, (float) -z));
    }

    /** Unit look direction in world space. */
    public double[] forward() {
        double cosPitch = Math.cos(pitch);
        return new double[]{
                Math.sin(yaw) * cosPitch,
                -Math.sin(pitch),
                -Math.cos(yaw) * cosPitch,
        };
    }
}
