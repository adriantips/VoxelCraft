package com.minecraft.net;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Wire framing and the id&harr;type registry. Every packet on the stream is
 * length-prefixed: {@code [int byteLength][byte id][body...]}. Framing means a
 * reader always consumes exactly one packet and an unknown id is a clean error
 * rather than a desynced stream. The registry is fixed at class-load time, so
 * both ends agree on ids as long as they run the same build.
 */
public final class Protocol {

    /** Generous ceiling so a corrupt length can't allocate a huge buffer. */
    private static final int MAX_PACKET_BYTES = 8 * 1024 * 1024;

    @FunctionalInterface
    public interface Reader {
        Packet read(DataInputStream in) throws IOException;
    }

    private static final Reader[] READERS = new Reader[256];
    private static final Map<Class<?>, Integer> IDS = new HashMap<>();
    private static int next;

    private static void register(Class<? extends Packet> type, Reader reader) {
        if (next >= READERS.length) {
            throw new IllegalStateException("Too many packet types");
        }
        int id = next++;
        READERS[id] = reader;
        IDS.put(type, id);
    }

    static {
        // C2S
        register(Packets.LoginRequest.class, Packets.LoginRequest::read);
        register(Packets.PlayerMove.class, Packets.PlayerMove::read);
        register(Packets.BlockBreak.class, Packets.BlockBreak::read);
        register(Packets.BlockPlace.class, Packets.BlockPlace::read);
        register(Packets.Attack.class, Packets.Attack::read);
        register(Packets.SlotClick.class, Packets.SlotClick::read);
        register(Packets.DropItem.class, Packets.DropItem::read);
        register(Packets.HeldItem.class, Packets.HeldItem::read);
        // Both directions
        register(Packets.Chat.class, Packets.Chat::read);
        register(Packets.Skin.class, Packets.Skin::read);
        // S2C
        register(Packets.LoginSuccess.class, Packets.LoginSuccess::read);
        register(Packets.ChunkData.class, Packets.ChunkData::read);
        register(Packets.ChunkUnload.class, Packets.ChunkUnload::read);
        register(Packets.BlockChange.class, Packets.BlockChange::read);
        register(Packets.SpawnPlayer.class, Packets.SpawnPlayer::read);
        register(Packets.SpawnMob.class, Packets.SpawnMob::read);
        register(Packets.EntityMove.class, Packets.EntityMove::read);
        register(Packets.EntityDestroy.class, Packets.EntityDestroy::read);
        register(Packets.Health.class, Packets.Health::read);
        register(Packets.Time.class, Packets.Time::read);
        register(Packets.Weather.class, Packets.Weather::read);
        register(Packets.SlotUpdate.class, Packets.SlotUpdate::read);
        register(Packets.InventoryFull.class, Packets.InventoryFull::read);
        register(Packets.CursorItem.class, Packets.CursorItem::read);
        register(Packets.EntityHeld.class, Packets.EntityHeld::read);
        register(Packets.Disconnect.class, Packets.Disconnect::read);
    }

    private Protocol() {
    }

    public static int idOf(Packet packet) {
        Integer id = IDS.get(packet.getClass());
        if (id == null) {
            throw new IllegalArgumentException("Unregistered packet: " + packet.getClass());
        }
        return id;
    }

    /** Frames and writes one packet, then flushes the stream. */
    public static void write(DataOutputStream out, Packet packet) throws IOException {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        DataOutputStream bodyOut = new DataOutputStream(body);
        bodyOut.writeByte(idOf(packet));
        packet.write(bodyOut);
        bodyOut.flush();

        byte[] bytes = body.toByteArray();
        out.writeInt(bytes.length);
        out.write(bytes);
        out.flush();
    }

    /** Reads exactly one framed packet, blocking until it arrives. */
    public static Packet read(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length < 1 || length > MAX_PACKET_BYTES) {
            throw new IOException("Bad packet length: " + length);
        }
        byte[] bytes = new byte[length];
        in.readFully(bytes);

        DataInputStream bodyIn = new DataInputStream(new ByteArrayInputStream(bytes));
        int id = bodyIn.readUnsignedByte();
        Reader reader = READERS[id];
        if (reader == null) {
            throw new IOException("Unknown packet id: " + id);
        }
        return reader.read(bodyIn);
    }

    /** Serializes a packet to its framed byte form (used by tests). */
    public static byte[] encode(Packet packet) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            write(new DataOutputStream(out), packet);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e); // ByteArray streams never throw
        }
    }
}
