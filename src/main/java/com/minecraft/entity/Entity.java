package com.minecraft.entity;

import com.minecraft.physics.AABB;
import com.minecraft.physics.Collision;
import com.minecraft.util.MathUtil;
import com.minecraft.world.World;

import java.util.List;

/**
 * Base entity: position is the center of the feet. Movement resolves block
 * collisions one axis at a time (Y, then X, then Z), the classic approach.
 */
public abstract class Entity {

    /** Non-final so the player can be moved between dimensions. */
    public World world;

    public double x, y, z;
    public double prevX, prevY, prevZ;
    public double velX, velY, velZ;
    public float yaw, pitch;
    public boolean onGround;
    /** Sideways motion was clipped by a block during the last move. */
    public boolean horizontalCollision;
    /** Blocks fallen since last leaving the ground; consumed by onLand. */
    public double fallDistance;

    public final double width;
    public final double height;

    protected Entity(World world, double width, double height) {
        this.world = world;
        this.width = width;
        this.height = height;
    }

    public void setPosition(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.prevX = x;
        this.prevY = y;
        this.prevZ = z;
    }

    public AABB boundingBox() {
        double half = width / 2;
        return new AABB(x - half, y, z - half, x + half, y + height, z + half);
    }

    public void move(double dx, double dy, double dz) {
        AABB box = boundingBox();
        List<AABB> cubes = Collision.collidingBoxes(world, box.expand(dx, dy, dz));

        double wantX = dx;
        double wantY = dy;
        double wantZ = dz;

        for (AABB cube : cubes) {
            dy = cube.clipY(box, dy);
        }
        box.move(0, dy, 0);

        for (AABB cube : cubes) {
            dx = cube.clipX(box, dx);
        }
        box.move(dx, 0, 0);

        for (AABB cube : cubes) {
            dz = cube.clipZ(box, dz);
        }
        box.move(0, 0, dz);

        onGround = wantY < 0 && dy != wantY;
        horizontalCollision = dx != wantX || dz != wantZ;
        if (dx != wantX) velX = 0;
        if (dy != wantY) velY = 0;
        if (dz != wantZ) velZ = 0;

        x = (box.minX + box.maxX) / 2;
        y = box.minY;
        z = (box.minZ + box.maxZ) / 2;

        if (dy < 0) {
            fallDistance -= dy;
        } else if (dy > 0) {
            fallDistance = 0;
        }
        if (onGround) {
            if (fallDistance > 0) {
                onLand(fallDistance);
            }
            fallDistance = 0;
        }
    }

    /** Called on touchdown with the total distance fallen, before the reset. */
    protected void onLand(double distance) {
    }

    /** True if any block overlapping the (slightly shrunk) box is liquid. */
    public boolean isInWater() {
        AABB box = boundingBox().grow(-0.1);
        int x0 = MathUtil.floor(box.minX);
        int x1 = MathUtil.floor(box.maxX);
        int y0 = MathUtil.floor(box.minY);
        int y1 = MathUtil.floor(box.maxY);
        int z0 = MathUtil.floor(box.minZ);
        int z1 = MathUtil.floor(box.maxZ);
        for (int bx = x0; bx <= x1; bx++) {
            for (int by = y0; by <= y1; by++) {
                for (int bz = z0; bz <= z1; bz++) {
                    if (world.getBlock(bx, by, bz).liquid) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
