package com.minecraft.world;

/**
 * 16x256x16 column of blocks. Coordinates passed to get/set are chunk-local
 * (x and z in [0,16), y in [0,256)).
 */
public class Chunk {

    public static final int WIDTH = 16;
    public static final int HEIGHT = 256;

    public final int chunkX;
    public final int chunkZ;

    /** Needs remeshing. */
    public boolean dirty = true;
    /** Terrain generator has run on this chunk. */
    public boolean generated = false;
    /** One above the highest non-air block; lets meshing skip empty sky. */
    public int maxY = 0;

    private final byte[] blocks = new byte[WIDTH * HEIGHT * WIDTH];
    /** Per-block state (redstone power, lever on/off, etc.); 0 for most. */
    private final byte[] metadata = new byte[WIDTH * HEIGHT * WIDTH];
    /** Sky light in the high nibble, block light in the low nibble. */
    private final byte[] light = new byte[WIDTH * HEIGHT * WIDTH];
    /** Lighting has been computed at least once. */
    public boolean lit = false;

    public Chunk(int chunkX, int chunkZ) {
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
    }

    public int getBlockId(int x, int y, int z) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT || z < 0 || z >= WIDTH) {
            return BlockRegistry.AIR;
        }
        return blocks[index(x, y, z)] & 0xFF;
    }

    public void setBlockId(int x, int y, int z, int id) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT || z < 0 || z >= WIDTH) {
            return;
        }
        blocks[index(x, y, z)] = (byte) id;
        if (id != BlockRegistry.AIR && y + 1 > maxY) {
            maxY = y + 1;
        }
    }

    public int getMetadata(int x, int y, int z) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT || z < 0 || z >= WIDTH) {
            return 0;
        }
        return metadata[index(x, y, z)] & 0xFF;
    }

    public void setMetadata(int x, int y, int z, int value) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT || z < 0 || z >= WIDTH) {
            return;
        }
        metadata[index(x, y, z)] = (byte) value;
    }

    /** Raw arrays for serialization; callers must not resize them. */
    public byte[] blockArray() {
        return blocks;
    }

    public byte[] metadataArray() {
        return metadata;
    }

    /** Restores block and metadata arrays from a save, recomputing maxY. */
    public void loadFrom(byte[] savedBlocks, byte[] savedMeta) {
        System.arraycopy(savedBlocks, 0, blocks, 0, Math.min(savedBlocks.length, blocks.length));
        System.arraycopy(savedMeta, 0, metadata, 0, Math.min(savedMeta.length, metadata.length));
        maxY = 0;
        for (int y = HEIGHT - 1; y >= 0; y--) {
            for (int i = 0; i < WIDTH * WIDTH; i++) {
                if (blocks[y * WIDTH * WIDTH + i] != 0) {
                    maxY = y + 1;
                    generated = true;
                    return;
                }
            }
        }
        generated = true;
    }

    public int getSkyLight(int x, int y, int z) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT || z < 0 || z >= WIDTH) {
            return 0;
        }
        return (light[index(x, y, z)] >> 4) & 0xF;
    }

    public int getBlockLight(int x, int y, int z) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT || z < 0 || z >= WIDTH) {
            return 0;
        }
        return light[index(x, y, z)] & 0xF;
    }

    /** Returns true if the stored value changed. */
    public boolean setSkyLight(int x, int y, int z, int level) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT || z < 0 || z >= WIDTH) {
            return false;
        }
        int i = index(x, y, z);
        int packed = (light[i] & 0x0F) | ((level & 0xF) << 4);
        if ((light[i] & 0xFF) == packed) {
            return false;
        }
        light[i] = (byte) packed;
        return true;
    }

    /** Returns true if the stored value changed. */
    public boolean setBlockLight(int x, int y, int z, int level) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT || z < 0 || z >= WIDTH) {
            return false;
        }
        int i = index(x, y, z);
        int packed = (light[i] & 0xF0) | (level & 0xF);
        if ((light[i] & 0xFF) == packed) {
            return false;
        }
        light[i] = (byte) packed;
        return true;
    }

    private static int index(int x, int y, int z) {
        return (y * WIDTH + z) * WIDTH + x;
    }
}
