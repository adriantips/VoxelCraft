package com.minecraft.util;

/**
 * View frustum extracted from a combined projection*view (clip) matrix using
 * the Gribb-Hartmann method. Used to cull chunks that fall entirely outside
 * the camera's view before they are drawn.
 */
public final class Frustum {

    // Six planes (left, right, bottom, top, near, far) as {a, b, c, d}.
    private final float[][] planes = new float[6][4];

    /** Rebuilds the frustum planes from a clip matrix (projection * view). */
    public void set(Mat4 clip) {
        float[] m = clip.m;
        // Row r of the column-major matrix: element(r, c) = m[c * 4 + r].
        float[] r0 = {m[0], m[4], m[8], m[12]};
        float[] r1 = {m[1], m[5], m[9], m[13]};
        float[] r2 = {m[2], m[6], m[10], m[14]};
        float[] r3 = {m[3], m[7], m[11], m[15]};
        setPlane(0, r3, r0, 1);   // left   = r3 + r0
        setPlane(1, r3, r0, -1);  // right  = r3 - r0
        setPlane(2, r3, r1, 1);   // bottom = r3 + r1
        setPlane(3, r3, r1, -1);  // top    = r3 - r1
        setPlane(4, r3, r2, 1);   // near   = r3 + r2
        setPlane(5, r3, r2, -1);  // far    = r3 - r2
    }

    private void setPlane(int i, float[] a, float[] b, int sign) {
        float x = a[0] + sign * b[0];
        float y = a[1] + sign * b[1];
        float z = a[2] + sign * b[2];
        float w = a[3] + sign * b[3];
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        if (len != 0f) {
            x /= len;
            y /= len;
            z /= len;
            w /= len;
        }
        planes[i][0] = x;
        planes[i][1] = y;
        planes[i][2] = z;
        planes[i][3] = w;
    }

    /** True if the axis-aligned box is at least partly inside the frustum. */
    public boolean intersectsAABB(float minX, float minY, float minZ,
                                  float maxX, float maxY, float maxZ) {
        for (float[] p : planes) {
            // Pick the box corner furthest along the plane normal; if even that
            // is behind the plane, the whole box is outside.
            float px = p[0] >= 0 ? maxX : minX;
            float py = p[1] >= 0 ? maxY : minY;
            float pz = p[2] >= 0 ? maxZ : minZ;
            if (p[0] * px + p[1] * py + p[2] * pz + p[3] < 0) {
                return false;
            }
        }
        return true;
    }
}
