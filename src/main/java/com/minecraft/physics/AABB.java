package com.minecraft.physics;

public class AABB {

    public double minX, minY, minZ;
    public double maxX, maxY, maxZ;

    public AABB(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
    }

    public AABB copy() {
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /** Grows the box toward the direction of motion (sweep volume). */
    public AABB expand(double dx, double dy, double dz) {
        AABB r = copy();
        if (dx < 0) r.minX += dx; else r.maxX += dx;
        if (dy < 0) r.minY += dy; else r.maxY += dy;
        if (dz < 0) r.minZ += dz; else r.maxZ += dz;
        return r;
    }

    public AABB grow(double amount) {
        return new AABB(minX - amount, minY - amount, minZ - amount,
                maxX + amount, maxY + amount, maxZ + amount);
    }

    public void move(double dx, double dy, double dz) {
        minX += dx;
        maxX += dx;
        minY += dy;
        maxY += dy;
        minZ += dz;
        maxZ += dz;
    }

    public boolean intersects(AABB other) {
        return other.maxX > minX && other.minX < maxX
                && other.maxY > minY && other.minY < maxY
                && other.maxZ > minZ && other.minZ < maxZ;
    }

    /**
     * Distance along the ray to the first intersection with this box (slab
     * method), or -1 when the ray misses. A ray starting inside hits at 0.
     * The direction need not be normalized; the result is in units of it.
     */
    public double rayIntersect(double ox, double oy, double oz, double dx, double dy, double dz) {
        double tMin = Double.NEGATIVE_INFINITY;
        double tMax = Double.POSITIVE_INFINITY;

        if (dx == 0) {
            if (ox < minX || ox > maxX) return -1;
        } else {
            double t1 = (minX - ox) / dx;
            double t2 = (maxX - ox) / dx;
            tMin = Math.max(tMin, Math.min(t1, t2));
            tMax = Math.min(tMax, Math.max(t1, t2));
        }
        if (dy == 0) {
            if (oy < minY || oy > maxY) return -1;
        } else {
            double t1 = (minY - oy) / dy;
            double t2 = (maxY - oy) / dy;
            tMin = Math.max(tMin, Math.min(t1, t2));
            tMax = Math.min(tMax, Math.max(t1, t2));
        }
        if (dz == 0) {
            if (oz < minZ || oz > maxZ) return -1;
        } else {
            double t1 = (minZ - oz) / dz;
            double t2 = (maxZ - oz) / dz;
            tMin = Math.max(tMin, Math.min(t1, t2));
            tMax = Math.min(tMax, Math.max(t1, t2));
        }

        if (tMax < tMin || tMax < 0) {
            return -1;
        }
        return Math.max(tMin, 0);
    }

    /**
     * Treating this box as a static obstacle, clamps the moving box's X
     * displacement so it stops at the obstacle instead of passing through.
     */
    public double clipX(AABB moving, double dx) {
        if (moving.maxY <= minY || moving.minY >= maxY) return dx;
        if (moving.maxZ <= minZ || moving.minZ >= maxZ) return dx;
        if (dx > 0 && moving.maxX <= minX) {
            dx = Math.min(dx, minX - moving.maxX);
        }
        if (dx < 0 && moving.minX >= maxX) {
            dx = Math.max(dx, maxX - moving.minX);
        }
        return dx;
    }

    public double clipY(AABB moving, double dy) {
        if (moving.maxX <= minX || moving.minX >= maxX) return dy;
        if (moving.maxZ <= minZ || moving.minZ >= maxZ) return dy;
        if (dy > 0 && moving.maxY <= minY) {
            dy = Math.min(dy, minY - moving.maxY);
        }
        if (dy < 0 && moving.minY >= maxY) {
            dy = Math.max(dy, maxY - moving.minY);
        }
        return dy;
    }

    public double clipZ(AABB moving, double dz) {
        if (moving.maxX <= minX || moving.minX >= maxX) return dz;
        if (moving.maxY <= minY || moving.minY >= maxY) return dz;
        if (dz > 0 && moving.maxZ <= minZ) {
            dz = Math.min(dz, minZ - moving.maxZ);
        }
        if (dz < 0 && moving.minZ >= maxZ) {
            dz = Math.max(dz, maxZ - moving.minZ);
        }
        return dz;
    }
}
