package com.minecraft.village;

import com.minecraft.util.BlockPos;
import com.minecraft.util.Direction;

/**
 * One placed structure: a footprint anchored at its min corner, a floor level,
 * and the direction its entrance faces (toward the path that seeded it). The
 * footprint is always axis-aligned (width along X, depth along Z); facing only
 * decides which wall holds the door.
 */
public final class VillagePiece {

    public final PieceType type;
    public final int minX;
    public final int minZ;
    public final int floorY;
    public final Direction facing;

    public VillagePiece(PieceType type, int minX, int minZ, int floorY, Direction facing) {
        this.type = type;
        this.minX = minX;
        this.minZ = minZ;
        this.floorY = floorY;
        this.facing = facing;
    }

    public int width() {
        return type.width;
    }

    public int depth() {
        return type.depth;
    }

    public int maxX() {
        return minX + type.width - 1;
    }

    public int maxZ() {
        return minZ + type.depth - 1;
    }

    public int centerX() {
        return minX + type.width / 2;
    }

    public int centerZ() {
        return minZ + type.depth / 2;
    }

    /** True if this footprint, grown by {@code margin}, touches another's. */
    public boolean overlaps(VillagePiece other, int margin) {
        return minX - margin <= other.maxX() && maxX() + margin >= other.minX
                && minZ - margin <= other.maxZ() && maxZ() + margin >= other.minZ;
    }

    /** True if any part of the footprint lies inside the given chunk column. */
    public boolean intersectsChunk(int chunkX, int chunkZ, int margin) {
        int cx0 = chunkX << 4;
        int cz0 = chunkZ << 4;
        return minX - margin <= cx0 + 15 && maxX() + margin >= cx0
                && minZ - margin <= cz0 + 15 && maxZ() + margin >= cz0;
    }

    /** Door cell (lower half) on the wall facing the path. */
    public BlockPos doorPos() {
        return switch (facing) {
            case NORTH -> new BlockPos(centerX(), floorY + 1, minZ);
            case SOUTH -> new BlockPos(centerX(), floorY + 1, maxZ());
            case WEST -> new BlockPos(minX, floorY + 1, centerZ());
            default -> new BlockPos(maxX(), floorY + 1, centerZ());
        };
    }
}
