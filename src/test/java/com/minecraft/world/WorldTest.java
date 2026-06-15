package com.minecraft.world;

import com.minecraft.util.Direction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldTest {

    @Test
    void chunkBlockRoundTrip() {
        Chunk chunk = new Chunk(0, 0);
        chunk.setBlockId(5, 70, 9, BlockRegistry.STONE);
        assertEquals(BlockRegistry.STONE, chunk.getBlockId(5, 70, 9));
        assertEquals(BlockRegistry.AIR, chunk.getBlockId(5, 71, 9));
        assertEquals(71, chunk.maxY);
    }

    @Test
    void chunkOutOfBoundsReadsAir() {
        Chunk chunk = new Chunk(0, 0);
        assertEquals(BlockRegistry.AIR, chunk.getBlockId(0, -1, 0));
        assertEquals(BlockRegistry.AIR, chunk.getBlockId(0, 256, 0));
        assertEquals(BlockRegistry.AIR, chunk.getBlockId(-1, 0, 0));
        assertEquals(BlockRegistry.AIR, chunk.getBlockId(0, 0, 16));
    }

    @Test
    void worldSetBlockSpansChunks() {
        World world = new World(0L);
        world.setBlock(-1, 64, -1, BlockRegistry.GLASS);
        world.setBlock(17, 64, 33, BlockRegistry.SAND);
        assertEquals(BlockRegistry.GLASS, world.getBlockId(-1, 64, -1));
        assertEquals(BlockRegistry.SAND, world.getBlockId(17, 64, 33));
        assertEquals(BlockRegistry.AIR, world.getBlockId(0, 64, 0));
    }

    @Test
    void generatorIsDeterministicForSameSeed() {
        ChunkGenerator a = new ChunkGenerator(42L);
        ChunkGenerator b = new ChunkGenerator(42L);
        Chunk chunkA = new Chunk(3, -2);
        Chunk chunkB = new Chunk(3, -2);
        a.generate(chunkA);
        b.generate(chunkB);
        for (int x = 0; x < Chunk.WIDTH; x++) {
            for (int y = 0; y < 128; y++) {
                for (int z = 0; z < Chunk.WIDTH; z++) {
                    assertEquals(chunkA.getBlockId(x, y, z), chunkB.getBlockId(x, y, z),
                            "mismatch at " + x + "," + y + "," + z);
                }
            }
        }
    }

    @Test
    void generatedChunkHasBedrockFloorAndSurface() {
        World world = new World(1234L);
        world.ensureChunksAround(8, 8, 0, Integer.MAX_VALUE);
        Chunk chunk = world.getChunk(0, 0);
        assertNotNull(chunk);
        assertTrue(chunk.generated);
        for (int x = 0; x < Chunk.WIDTH; x++) {
            for (int z = 0; z < Chunk.WIDTH; z++) {
                assertEquals(BlockRegistry.BEDROCK, chunk.getBlockId(x, 0, z));
            }
        }
        assertTrue(world.topSolidY(8, 8) > 0);
    }

    @Test
    void furnaceBlockSwapsBetweenLitAndUnlit() {
        World world = new World(0L);
        world.setBlock(0, 64, 0, BlockRegistry.FURNACE);
        com.minecraft.block.FurnaceEntity furnace = world.furnaceAt(0, 64, 0);
        furnace.input = new com.minecraft.item.ItemStack(BlockRegistry.SAND, 1);
        furnace.fuel = new com.minecraft.item.ItemStack(com.minecraft.item.ItemRegistry.STICK, 1);

        world.tickFurnaces();
        assertEquals(BlockRegistry.FURNACE_LIT, world.getBlockId(0, 64, 0));

        // A stick burns 100 ticks: too short to finish the sand, then out.
        for (int i = 0; i < 100; i++) {
            world.tickFurnaces();
        }
        assertEquals(BlockRegistry.FURNACE, world.getBlockId(0, 64, 0));
        assertTrue(world.furnaceAt(0, 64, 0).output.isEmpty());
    }

    @Test
    void furnaceEntityIsDroppedWhenItsBlockDisappears() {
        World world = new World(0L);
        world.setBlock(0, 64, 0, BlockRegistry.FURNACE);
        world.furnaceAt(0, 64, 0).fuel = new com.minecraft.item.ItemStack(
                com.minecraft.item.ItemRegistry.COAL, 1);

        world.setBlock(0, 64, 0, BlockRegistry.AIR);
        world.tickFurnaces();
        // A fresh entity proves the stale one was discarded.
        assertTrue(world.furnaceAt(0, 64, 0).fuel.isEmpty());
    }

    @Test
    void raycastHitsBlockAndReportsEntryFace() {
        World world = new World(0L);
        world.setBlock(0, 64, 0, BlockRegistry.STONE);

        World.RayHit hit = world.raycast(0.5, 64.5, -2.0, 0, 0, 1, 5.0);
        assertNotNull(hit);
        assertEquals(0, hit.x());
        assertEquals(64, hit.y());
        assertEquals(0, hit.z());
        assertEquals(Direction.NORTH, hit.face());

        World.RayHit top = world.raycast(0.5, 66.0, 0.5, 0, -1, 0, 5.0);
        assertNotNull(top);
        assertEquals(Direction.UP, top.face());

        assertNull(world.raycast(0.5, 64.5, -20.0, 0, 0, 1, 5.0));
    }

    @Test
    void raycastIgnoresLiquids() {
        World world = new World(0L);
        world.setBlock(0, 64, 0, BlockRegistry.WATER);
        world.setBlock(0, 64, 1, BlockRegistry.STONE);
        World.RayHit hit = world.raycast(0.5, 64.5, -2.0, 0, 0, 1, 6.0);
        assertNotNull(hit);
        assertEquals(1, hit.z());
    }
}
