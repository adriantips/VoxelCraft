package com.minecraft.village;

import com.minecraft.util.BlockPos;
import com.minecraft.util.Direction;
import com.minecraft.world.BlockRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Stamps the blocks of each {@link VillagePiece} and reports the interior
 * feature positions (beds, workstations, loot chest) the village layout needs.
 * Build and feature-position code share the same offset formulas so the blocks
 * placed always match the recorded metadata.
 */
public final class VillagePieces {

    private static final int AIR = BlockRegistry.AIR;
    private static final int WALL_HEIGHT = 3;

    private VillagePieces() {
    }

    /** Stamps one piece into the sink (clipped to whatever region it owns). */
    public static void build(BlockSink sink, VillagePiece piece, VillageStyle style, Random rng) {
        switch (piece.type) {
            case WELL -> buildWell(sink, piece, style);
            case FARM -> buildFarm(sink, piece, style, rng);
            case CHURCH -> buildChurch(sink, piece, style);
            default -> buildHouse(sink, piece, style, rng);
        }
    }

    // ---- terrain levelling ----------------------------------------------

    /** Foundation pedestal below the floor and cleared air above it. */
    private static void prepSite(BlockSink sink, VillagePiece piece, VillageStyle style, int headroom) {
        for (int x = piece.minX; x <= piece.maxX(); x++) {
            for (int z = piece.minZ; z <= piece.maxZ(); z++) {
                for (int y = piece.floorY - 4; y < piece.floorY; y++) {
                    sink.set(x, y, z, style.foundation);
                }
                for (int y = piece.floorY; y <= piece.floorY + headroom; y++) {
                    sink.set(x, y, z, AIR);
                }
            }
        }
    }

    private static void floor(BlockSink sink, VillagePiece piece, int id) {
        for (int x = piece.minX; x <= piece.maxX(); x++) {
            for (int z = piece.minZ; z <= piece.maxZ(); z++) {
                sink.set(x, piece.floorY, z, id);
            }
        }
    }

    // ---- houses (small, large, library, blacksmith) ----------------------

    private static void buildHouse(BlockSink sink, VillagePiece piece, VillageStyle style, Random rng) {
        prepSite(sink, piece, style, WALL_HEIGHT + 4);
        floor(sink, piece, style.floor);

        int x0 = piece.minX;
        int z0 = piece.minZ;
        int x1 = piece.maxX();
        int z1 = piece.maxZ();
        int wallTop = piece.floorY + WALL_HEIGHT;

        // Walls with log/sandstone corner posts.
        for (int y = piece.floorY + 1; y <= wallTop; y++) {
            for (int x = x0; x <= x1; x++) {
                wall(sink, x, y, z0, x, x0, x1, style);
                wall(sink, x, y, z1, x, x0, x1, style);
            }
            for (int z = z0; z <= z1; z++) {
                wall(sink, x0, y, z, z, z0, z1, style);
                wall(sink, x1, y, z, z, z0, z1, style);
            }
        }
        cornerPosts(sink, x0, z0, x1, z1, piece.floorY + 1, wallTop, style.corner);
        windows(sink, piece, style);
        roof(sink, piece, style, wallTop);
        carveDoor(sink, piece);

        // Interior features per piece type.
        for (int[] w : workstations(piece)) {
            sink.set(w[0], w[1], w[2], w[3]);
        }
        for (BlockPos bed : beds(piece)) {
            sink.set(bed.x(), bed.y(), bed.z(), BlockRegistry.BED);
        }
        int[] chest = chest(piece);
        if (chest != null) {
            sink.set(chest[0], chest[1], chest[2], BlockRegistry.CHEST);
        }
        if (piece.type == PieceType.BLACKSMITH) {
            buildForge(sink, piece);
        }
        if (piece.type == PieceType.LIBRARY) {
            lineBookshelves(sink, piece);
        }
        // A torch on an inner wall for light.
        sink.set(piece.centerX(), piece.floorY + 2, piece.centerZ(), BlockRegistry.TORCH);
    }

    private static void wall(BlockSink sink, int x, int y, int z, int along, int lo, int hi, VillageStyle style) {
        sink.set(x, y, z, style.wall);
    }

    private static void cornerPosts(BlockSink sink, int x0, int z0, int x1, int z1,
                                    int yLo, int yHi, int cornerId) {
        for (int y = yLo; y <= yHi; y++) {
            sink.set(x0, y, z0, cornerId);
            sink.set(x1, y, z0, cornerId);
            sink.set(x0, y, z1, cornerId);
            sink.set(x1, y, z1, cornerId);
        }
    }

    /** Two glass windows on each long wall at eye height. */
    private static void windows(BlockSink sink, VillagePiece piece, VillageStyle style) {
        int y = piece.floorY + 2;
        int x0 = piece.minX;
        int z0 = piece.minZ;
        int x1 = piece.maxX();
        int z1 = piece.maxZ();
        int qx = (x1 - x0) / 3;
        int qz = (z1 - z0) / 3;
        sink.set(x0 + qx, y, z0, BlockRegistry.GLASS);
        sink.set(x1 - qx, y, z0, BlockRegistry.GLASS);
        sink.set(x0 + qx, y, z1, BlockRegistry.GLASS);
        sink.set(x1 - qx, y, z1, BlockRegistry.GLASS);
        sink.set(x0, y, z0 + qz, BlockRegistry.GLASS);
        sink.set(x0, y, z1 - qz, BlockRegistry.GLASS);
        sink.set(x1, y, z0 + qz, BlockRegistry.GLASS);
        sink.set(x1, y, z1 - qz, BlockRegistry.GLASS);
    }

    /** Flat roof (desert) or a pitched roof stepping inward (others). */
    private static void roof(BlockSink sink, VillagePiece piece, VillageStyle style, int wallTop) {
        int x0 = piece.minX;
        int z0 = piece.minZ;
        int x1 = piece.maxX();
        int z1 = piece.maxZ();
        if (style.flatRoof) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    sink.set(x, wallTop + 1, z, style.roof);
                }
            }
            return;
        }
        int y = wallTop + 1;
        int layer = 0;
        while (x0 + layer <= x1 - layer && z0 + layer <= z1 - layer) {
            for (int x = x0 + layer; x <= x1 - layer; x++) {
                sink.set(x, y, z0 + layer, style.roof);
                sink.set(x, y, z1 - layer, style.roof);
            }
            for (int z = z0 + layer; z <= z1 - layer; z++) {
                sink.set(x0 + layer, y, z, style.roof);
                sink.set(x1 - layer, y, z, style.roof);
            }
            y++;
            layer++;
        }
    }

    /** Cuts a two-tall doorway in the wall facing the path. */
    private static void carveDoor(BlockSink sink, VillagePiece piece) {
        BlockPos door = piece.doorPos();
        sink.set(door.x(), door.y(), door.z(), BlockRegistry.WOODEN_DOOR);
        sink.set(door.x(), door.y() + 1, door.z(), BlockRegistry.WOODEN_DOOR);
    }

    /** A forge corner: lava pool, furnace and crafting table. */
    private static void buildForge(BlockSink sink, VillagePiece piece) {
        int fx = piece.minX + 1;
        int fz = piece.minZ + 1;
        // 2x2 lava pool sunk one block.
        for (int dx = 0; dx < 2; dx++) {
            for (int dz = 0; dz < 2; dz++) {
                sink.set(fx + dx, piece.floorY, fz + dz, BlockRegistry.LAVA);
            }
        }
        sink.set(piece.maxX() - 1, piece.floorY + 1, piece.minZ + 1, BlockRegistry.FURNACE);
        sink.set(piece.maxX() - 1, piece.floorY + 1, piece.maxZ() - 1, BlockRegistry.CRAFTING_TABLE);
        // Chimney rising two above the roof.
        int top = piece.floorY + WALL_HEIGHT + 3;
        for (int y = piece.floorY + 1; y <= top; y++) {
            sink.set(fx, y, fz, BlockRegistry.COBBLESTONE);
        }
    }

    /** Bookshelves stacked two high along the interior walls. */
    private static void lineBookshelves(BlockSink sink, VillagePiece piece) {
        int y0 = piece.floorY + 1;
        for (int x = piece.minX + 1; x <= piece.maxX() - 1; x += 2) {
            sink.set(x, y0, piece.minZ + 1, BlockRegistry.BOOKSHELF);
            sink.set(x, y0 + 1, piece.minZ + 1, BlockRegistry.BOOKSHELF);
        }
        sink.set(piece.maxX() - 1, y0, piece.maxZ() - 1, BlockRegistry.CRAFTING_TABLE);
    }

    // ---- well ------------------------------------------------------------

    private static void buildWell(BlockSink sink, VillagePiece piece, VillageStyle style) {
        prepSite(sink, piece, style, 5);
        int x0 = piece.minX;
        int z0 = piece.minZ;
        int cx = piece.centerX();
        int cz = piece.centerZ();
        // 3x3 cobble rim with a water source in the middle.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                sink.set(cx + dx, piece.floorY, cz + dz, BlockRegistry.COBBLESTONE);
            }
        }
        sink.set(cx, piece.floorY, cz, BlockRegistry.WATER);
        // Four corner pillars, 3 tall, with a fence crossbeam roof.
        int top = piece.floorY + 3;
        int[][] corners = {{cx - 1, cz - 1}, {cx + 1, cz - 1}, {cx - 1, cz + 1}, {cx + 1, cz + 1}};
        for (int[] c : corners) {
            for (int y = piece.floorY + 1; y <= top; y++) {
                sink.set(c[0], y, c[1], BlockRegistry.COBBLESTONE);
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                sink.set(cx + dx, top + 1, cz + dz, BlockRegistry.FENCE);
            }
        }
        sink.set(cx, top, cz, BlockRegistry.FENCE_GATE);
    }

    // ---- farm ------------------------------------------------------------

    private static void buildFarm(BlockSink sink, VillagePiece piece, VillageStyle style, Random rng) {
        prepSite(sink, piece, style, 3);
        int x0 = piece.minX;
        int z0 = piece.minZ;
        int x1 = piece.maxX();
        int z1 = piece.maxZ();
        // Fence border with a gate facing the path.
        for (int x = x0; x <= x1; x++) {
            sink.set(x, piece.floorY + 1, z0, BlockRegistry.FENCE);
            sink.set(x, piece.floorY + 1, z1, BlockRegistry.FENCE);
        }
        for (int z = z0; z <= z1; z++) {
            sink.set(x0, piece.floorY + 1, z, BlockRegistry.FENCE);
            sink.set(x1, piece.floorY + 1, z, BlockRegistry.FENCE);
        }
        BlockPos door = piece.doorPos();
        sink.set(door.x(), piece.floorY + 1, door.z(), BlockRegistry.FENCE_GATE);

        int midX = piece.centerX();
        for (int x = x0 + 1; x <= x1 - 1; x++) {
            for (int z = z0 + 1; z <= z1 - 1; z++) {
                if (x == midX) {
                    // Central water channel.
                    sink.set(x, piece.floorY, z, BlockRegistry.WATER);
                } else {
                    sink.set(x, piece.floorY, z, BlockRegistry.FARMLAND);
                    sink.set(x, piece.floorY + 1, z, BlockRegistry.WHEAT_CROP);
                }
            }
        }
        // The composter sits just outside the crop bed (farmer workstation).
        int[] w = workstations(piece).get(0);
        sink.set(w[0], w[1], w[2], w[3]);
    }

    // ---- church / watchtower ---------------------------------------------

    private static void buildChurch(BlockSink sink, VillagePiece piece, VillageStyle style) {
        prepSite(sink, piece, style, 10);
        floor(sink, piece, style.floor);
        int x0 = piece.minX;
        int z0 = piece.minZ;
        int x1 = piece.maxX();
        int z1 = piece.maxZ();
        int top = piece.floorY + 8;
        // Hollow cobblestone tower.
        for (int y = piece.floorY + 1; y <= top; y++) {
            for (int x = x0; x <= x1; x++) {
                sink.set(x, y, z0, BlockRegistry.COBBLESTONE);
                sink.set(x, y, z1, BlockRegistry.COBBLESTONE);
            }
            for (int z = z0; z <= z1; z++) {
                sink.set(x0, y, z, BlockRegistry.COBBLESTONE);
                sink.set(x1, y, z, BlockRegistry.COBBLESTONE);
            }
        }
        // Interior ladder up one wall.
        for (int y = piece.floorY + 1; y <= top; y++) {
            sink.set(x0 + 1, y, z0 + 1, BlockRegistry.LADDER);
        }
        // Platform with a fence railing at the top.
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                sink.set(x, top, z, style.floor);
            }
        }
        for (int x = x0; x <= x1; x++) {
            sink.set(x, top + 1, z0, BlockRegistry.FENCE);
            sink.set(x, top + 1, z1, BlockRegistry.FENCE);
        }
        for (int z = z0; z <= z1; z++) {
            sink.set(x0, top + 1, z, BlockRegistry.FENCE);
            sink.set(x1, top + 1, z, BlockRegistry.FENCE);
        }
        carveDoor(sink, piece);
        // Brewing stand inside (cleric workstation).
        for (int[] w : workstations(piece)) {
            sink.set(w[0], w[1], w[2], w[3]);
        }
    }

    // ---- feature positions (shared by build and the layout) --------------

    /** Workstation blocks {x, y, z, blockId} inside a piece (may be empty). */
    public static List<int[]> workstations(VillagePiece piece) {
        List<int[]> out = new ArrayList<>();
        int y = piece.floorY + 1;
        switch (piece.type) {
            case FARM -> out.add(new int[]{piece.minX, y, piece.minZ, BlockRegistry.COMPOSTER});
            case LIBRARY -> out.add(new int[]{piece.maxX() - 1, y, piece.minZ + 1, BlockRegistry.LECTERN});
            case BLACKSMITH -> out.add(new int[]{piece.minX + 1, y, piece.maxZ() - 1, BlockRegistry.BLAST_FURNACE});
            case CHURCH -> out.add(new int[]{piece.centerX(), y, piece.centerZ(), BlockRegistry.BREWING_STAND});
            case HOUSE_SMALL -> out.add(new int[]{piece.maxX() - 1, y, piece.minZ + 1, BlockRegistry.SMOKER});
            default -> {
            }
        }
        return out;
    }

    /** Bed positions inside a piece (houses sleep villagers). */
    public static List<BlockPos> beds(VillagePiece piece) {
        List<BlockPos> out = new ArrayList<>();
        int y = piece.floorY + 1;
        switch (piece.type) {
            case HOUSE_SMALL, LIBRARY -> out.add(new BlockPos(piece.minX + 1, y, piece.maxZ() - 1));
            case HOUSE_LARGE -> {
                out.add(new BlockPos(piece.minX + 1, y, piece.maxZ() - 1));
                out.add(new BlockPos(piece.maxX() - 1, y, piece.maxZ() - 1));
            }
            default -> {
            }
        }
        return out;
    }

    /** Loot chest position, or null if this piece has none (blacksmith only). */
    public static int[] chest(VillagePiece piece) {
        if (piece.type == PieceType.BLACKSMITH) {
            return new int[]{piece.minX + 2, piece.floorY + 1, piece.maxZ() - 1};
        }
        return null;
    }
}
