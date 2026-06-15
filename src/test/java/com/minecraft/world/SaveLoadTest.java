package com.minecraft.world;

import com.minecraft.entity.Player;
import com.minecraft.item.Inventory;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SaveLoadTest {

    @Test
    void nbtRoundTripsEveryTagType() throws IOException {
        NbtCompound tag = new NbtCompound();
        tag.putByte("b", 7);
        tag.putInt("i", -123456);
        tag.putLong("l", 9_000_000_000L);
        tag.putFloat("f", 1.5f);
        tag.putDouble("d", 3.14159);
        tag.putString("s", "hello");
        tag.putByteArray("ba", new byte[]{1, 2, 3, -4});
        tag.putIntArray("ia", new int[]{10, 20, 30});

        NbtCompound nested = new NbtCompound();
        nested.putInt("n", 42);
        tag.putCompound("c", nested);

        List<NbtCompound> list = new ArrayList<>();
        NbtCompound item = new NbtCompound();
        item.putInt("v", 99);
        list.add(item);
        tag.putList("list", list);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            tag.write(out);
        }
        NbtCompound back = NbtCompound.read(
                new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));

        assertEquals(7, back.getByte("b"));
        assertEquals(-123456, back.getInt("i"));
        assertEquals(9_000_000_000L, back.getLong("l"));
        assertEquals(1.5f, back.getFloat("f"));
        assertEquals(3.14159, back.getDouble("d"));
        assertEquals("hello", back.getString("s"));
        assertArrayEquals(new byte[]{1, 2, 3, -4}, back.getByteArray("ba"));
        assertArrayEquals(new int[]{10, 20, 30}, back.getIntArray("ia"));
        assertEquals(42, back.getCompound("c").getInt("n"));
        assertEquals(99, back.getList("list").get(0).getInt("v"));
    }

    @Test
    void chunkBlocksAndMetadataSurviveSaveLoad(@TempDir File dir) {
        SaveLoad save = new SaveLoad(dir);
        World.ChunkStore store = save.storeFor(Dimension.OVERWORLD);

        Chunk chunk = new Chunk(2, -3);
        chunk.setBlockId(1, 5, 1, BlockRegistry.STONE);
        chunk.setBlockId(2, 70, 4, BlockRegistry.REDSTONE_WIRE);
        chunk.setMetadata(2, 70, 4, 11);
        chunk.setBlockId(15, 200, 15, BlockRegistry.GLOWSTONE);
        store.save(chunk);

        Chunk loaded = store.load(2, -3);
        assertEquals(BlockRegistry.STONE, loaded.getBlockId(1, 5, 1));
        assertEquals(BlockRegistry.REDSTONE_WIRE, loaded.getBlockId(2, 70, 4));
        assertEquals(11, loaded.getMetadata(2, 70, 4), "wire power level persists");
        assertEquals(BlockRegistry.GLOWSTONE, loaded.getBlockId(15, 200, 15));
        assertEquals(201, loaded.maxY, "maxY is rebuilt from the saved blocks");

        assertNull(store.load(9, 9), "an unsaved chunk loads as null");
    }

    @Test
    void chunkRoundTripsThroughWorldStore(@TempDir File dir) {
        SaveLoad save = new SaveLoad(dir);
        World world = new World(1234L);
        world.setChunkStore(save.storeFor(Dimension.OVERWORLD));
        world.setBlock(40, 64, 40, BlockRegistry.DIAMOND_ORE);
        world.saveAll();

        // A second world over the same store loads the saved block instead of
        // regenerating it.
        World reopened = new World(1234L);
        reopened.setChunkStore(save.storeFor(Dimension.OVERWORLD));
        reopened.ensureChunksAround(40, 40, 1, Integer.MAX_VALUE);
        assertEquals(BlockRegistry.DIAMOND_ORE, reopened.getBlockId(40, 64, 40));
    }

    @Test
    void levelMetadataAndPlayerRoundTrip(@TempDir File dir) {
        SaveLoad save = new SaveLoad(dir);
        World world = new World(777L);
        world.setTime(13500);
        Player player = new Player(world);
        player.setPosition(12.5, 70.0, -8.25);
        player.yaw = 1.25f;
        player.pitch = -0.5f;
        player.health = 14;
        player.selectedSlot = 3;
        player.inventory.add(BlockRegistry.COBBLESTONE, 40);
        player.inventory.set(5, new ItemStack(ItemRegistry.IRON_PICKAXE, 1, 37));

        Map<Dimension, World> worlds = Map.of(Dimension.OVERWORLD, world);
        save.saveLevel(777L, 8.5, 8.5, player, worlds);

        SaveLoad.LevelData data = save.loadLevel();
        assertEquals(777L, data.seed);
        assertEquals(8.5, data.spawnX);
        assertEquals(Dimension.OVERWORLD, data.dimension);
        assertEquals(12.5, data.x);
        assertEquals(70.0, data.y);
        assertEquals(-8.25, data.z);
        assertEquals(1.25f, data.yaw);
        assertEquals(14, data.health);
        assertEquals(3, data.selectedSlot);
        assertEquals(13500L, data.times.get(Dimension.OVERWORLD));

        ItemStack cobble = data.inventory[0];
        assertEquals(BlockRegistry.COBBLESTONE, cobble.id());
        assertEquals(40, cobble.count());
        ItemStack pick = data.inventory[5];
        assertEquals(ItemRegistry.IRON_PICKAXE, pick.id());
        assertEquals(37, pick.damage(), "tool wear is preserved across a save");
    }

    @Test
    void noSaveYieldsNullLevel(@TempDir File dir) {
        SaveLoad save = new SaveLoad(new File(dir, "fresh"));
        assertNull(save.loadLevel());
    }

    @Test
    void twoSessionsPreserveTerrainRedstoneAndPlayer(@TempDir File dir) {
        SaveLoad save = new SaveLoad(dir);
        long seed = 555L;

        // Session one: build a little redstone line and save like Game does.
        World first = new World(seed);
        first.setChunkStore(save.storeFor(Dimension.OVERWORLD));
        first.ensureChunksAround(8, 8, 1, Integer.MAX_VALUE);
        first.setBlock(10, 65, 8, BlockRegistry.LEVER);
        first.setMeta(10, 65, 8, 1); // lever on
        first.setBlock(9, 65, 8, BlockRegistry.REDSTONE_WIRE);
        first.setBlock(8, 65, 8, BlockRegistry.REDSTONE_WIRE);
        Player player = new Player(first);
        player.setPosition(8.5, 66, 8.5);
        player.inventory.add(ItemRegistry.DIAMOND, 5);
        save.saveLevel(seed, 8.5, 8.5, player, Map.of(Dimension.OVERWORLD, first));
        first.saveAll();

        // Session two: reload metadata, reopen the world over the same store.
        SaveLoad.LevelData data = save.loadLevel();
        assertEquals(seed, data.seed);
        assertEquals(ItemRegistry.DIAMOND, data.inventory[0].id());
        assertEquals(5, data.inventory[0].count());

        World second = new World(data.seed);
        second.setChunkStore(save.storeFor(Dimension.OVERWORLD));
        second.ensureChunksAround(8, 8, 1, Integer.MAX_VALUE);
        assertEquals(BlockRegistry.LEVER, second.getBlockId(10, 65, 8));
        assertEquals(BlockRegistry.REDSTONE_WIRE, second.getBlockId(9, 65, 8));

        // The redstone set was rebuilt on load, so the simulation still runs.
        second.tickRedstone();
        assertEquals(15, second.getMeta(9, 65, 8), "lever re-powers adjacent dust after load");
        assertEquals(14, second.getMeta(8, 65, 8), "signal still attenuates after load");
    }
}
