package com.minecraft.net;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/** Every packet type must survive a framed encode/decode round trip intact. */
class ProtocolTest {

    private static Packet roundTrip(Packet packet) {
        byte[] bytes = Protocol.encode(packet);
        try {
            return Protocol.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes)));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void scalarPacketsRoundTrip() {
        List<Packet> packets = List.of(
                new Packets.LoginRequest("Steve"),
                new Packets.PlayerMove(1.5, 64.0, -2.25, 0.5f, -0.25f, true),
                new Packets.BlockBreak(10, 20, 30),
                new Packets.BlockPlace(10, 20, 30, 4),
                new Packets.Attack(7),
                new Packets.Chat("hello world"),
                new Packets.LoginSuccess(3, 123456789L, "OVERWORLD", 2000L,
                        8.5, 70.0, 8.5, 1.0f, -0.5f, 20),
                new Packets.ChunkUnload(-3, 5),
                new Packets.BlockChange(1, 2, 3, 12, 4),
                new Packets.SpawnPlayer(9, "Alex", 1.0, 2.0, 3.0, 0.1f, 0.2f),
                new Packets.SpawnMob(11, 2, 4.0, 5.0, 6.0, 1.57f),
                new Packets.EntityMove(11, 4.0, 5.0, 6.0, 1.0f, 0.5f, -0.3f),
                new Packets.EntityDestroy(11),
                new Packets.Health(15),
                new Packets.Time(13_000L),
                new Packets.Weather(2, 6000, 0.5f, 0.25f),
                new Packets.DropItem(true),
                new Packets.Disconnect("bye"));

        for (Packet packet : packets) {
            assertEquals(packet, roundTrip(packet),
                    "round trip changed " + packet.getClass().getSimpleName());
        }
    }

    @Test
    void inventoryPacketsPreserveStacks() {
        com.minecraft.item.ItemStack[] slots = {
                com.minecraft.item.ItemStack.empty(),
                new com.minecraft.item.ItemStack(5, 30),
                new com.minecraft.item.ItemStack(300, 1, 42), // damaged tool
        };
        Packets.InventoryFull full = (Packets.InventoryFull) roundTrip(new Packets.InventoryFull(0, slots));
        assertEquals(3, full.slots().length);
        assertEquals(5, full.slots()[1].id());
        assertEquals(30, full.slots()[1].count());
        assertEquals(42, full.slots()[2].damage());

        Packets.SlotClick click = (Packets.SlotClick) roundTrip(
                new Packets.SlotClick(0, 17, 1, 2, new com.minecraft.item.ItemStack(9, 12)));
        assertEquals(17, click.slotIndex());
        assertEquals(2, click.clickType());
        assertEquals(9, click.cursor().id());
        assertEquals(12, click.cursor().count());

        Packets.CursorItem cursor = (Packets.CursorItem) roundTrip(
                new Packets.CursorItem(new com.minecraft.item.ItemStack(2, 7)));
        assertEquals(2, cursor.cursor().id());

        Packets.EntityHeld held = (Packets.EntityHeld) roundTrip(
                new Packets.EntityHeld(4, 3, new com.minecraft.item.ItemStack(1, 1)));
        assertEquals(4, held.entityId());
        assertEquals(3, held.slot());
    }

    @Test
    void chunkDataPreservesArrays() {
        byte[] blocks = new byte[65536];
        byte[] meta = new byte[65536];
        for (int i = 0; i < blocks.length; i++) {
            blocks[i] = (byte) (i * 31);
            meta[i] = (byte) (i * 7);
        }
        Packet decoded = roundTrip(new Packets.ChunkData(2, -4, blocks, meta));
        Packets.ChunkData chunk = assertInstanceOf(Packets.ChunkData.class, decoded);
        assertEquals(2, chunk.chunkX());
        assertEquals(-4, chunk.chunkZ());
        assertArrayEquals(blocks, chunk.blocks());
        assertArrayEquals(meta, chunk.meta());
    }

    @Test
    void unknownIdIsRejected() {
        // A frame whose single byte is an unregistered id must throw, not desync.
        byte[] frame = {0, 0, 0, 1, (byte) 250};
        try {
            Protocol.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(frame)));
            throw new AssertionError("expected an IOException for unknown id");
        } catch (java.io.IOException expected) {
            // ok
        }
    }
}
