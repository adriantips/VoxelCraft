package com.minecraft.mod;

/**
 * Fired after a chunk's base terrain is generated, so mods can add ores,
 * structures or decorations. {@code chunkX}/{@code chunkZ} are chunk coords
 * (block coords >> 4).
 */
public final class ChunkPopulateEvent extends ModEvent {

    public final WorldAccessor world;
    public final int chunkX;
    public final int chunkZ;

    public ChunkPopulateEvent(WorldAccessor world, int chunkX, int chunkZ) {
        this.world = world;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
    }

    @Override
    public EventType type() {
        return EventType.CHUNK_POPULATE;
    }
}
