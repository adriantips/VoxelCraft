package com.minecraft.audio;

import com.minecraft.world.BlockRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Block ids must map to the right material sound family. */
class SoundRegistryTest {

    @Test
    void materialGroupsMatchBlocks() {
        assertEquals(SoundRegistry.GROUP_GRASS, SoundRegistry.digGroup(BlockRegistry.GRASS));
        assertEquals(SoundRegistry.GROUP_GRAVEL, SoundRegistry.digGroup(BlockRegistry.DIRT));
        assertEquals(SoundRegistry.GROUP_GRAVEL, SoundRegistry.digGroup(BlockRegistry.GRAVEL));
        assertEquals(SoundRegistry.GROUP_SAND, SoundRegistry.digGroup(BlockRegistry.SAND));
        assertEquals(SoundRegistry.GROUP_WOOD, SoundRegistry.digGroup(BlockRegistry.LOG));
        assertEquals(SoundRegistry.GROUP_WOOD, SoundRegistry.digGroup(BlockRegistry.PLANKS));
        assertEquals(SoundRegistry.GROUP_GLASS, SoundRegistry.digGroup(BlockRegistry.GLASS));
        assertEquals(SoundRegistry.GROUP_CLOTH, SoundRegistry.digGroup(BlockRegistry.WOOL));
        assertEquals(SoundRegistry.GROUP_STONE, SoundRegistry.digGroup(BlockRegistry.STONE));
        // Anything unmapped falls back to stone.
        assertEquals(SoundRegistry.GROUP_STONE, SoundRegistry.digGroup(BlockRegistry.BEDROCK));
    }
}
