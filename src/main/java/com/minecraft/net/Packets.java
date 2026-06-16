package com.minecraft.net;

import com.minecraft.item.ItemStack;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * All wire message types as immutable records, grouped here so the protocol is
 * readable in one place. Direction is noted per type (C2S = client to server,
 * S2C = server to client); {@link Chat} flows both ways. Each record carries a
 * {@code write} body serializer and a static {@code read} factory registered in
 * {@link Protocol}.
 */
public final class Packets {

    private Packets() {
    }

    static void writeBytes(DataOutputStream out, byte[] b) throws IOException {
        out.writeInt(b.length);
        out.write(b);
    }

    static byte[] readBytes(DataInputStream in) throws IOException {
        byte[] b = new byte[in.readInt()];
        in.readFully(b);
        return b;
    }

    /** Serializes an item stack (id, count, damage and optional NBT tag). */
    static void writeStack(DataOutputStream out, ItemStack stack) throws IOException {
        if (stack == null || stack.isEmpty()) {
            out.writeInt(0);
            return;
        }
        out.writeInt(stack.id());
        out.writeInt(stack.count());
        out.writeInt(stack.damage());
        String tag = stack.tag();
        out.writeBoolean(tag != null);
        if (tag != null) {
            out.writeUTF(tag);
        }
    }

    /** Reads a stack written by {@link #writeStack}; id 0 means empty. */
    static ItemStack readStack(DataInputStream in) throws IOException {
        int id = in.readInt();
        if (id == 0) {
            return ItemStack.empty();
        }
        ItemStack stack = new ItemStack(id, in.readInt(), in.readInt());
        if (in.readBoolean()) {
            stack.setTag(in.readUTF());
        }
        return stack;
    }

    static void writeStacks(DataOutputStream out, ItemStack[] stacks) throws IOException {
        out.writeInt(stacks.length);
        for (ItemStack stack : stacks) {
            writeStack(out, stack);
        }
    }

    static ItemStack[] readStacks(DataInputStream in) throws IOException {
        ItemStack[] stacks = new ItemStack[in.readInt()];
        for (int i = 0; i < stacks.length; i++) {
            stacks[i] = readStack(in);
        }
        return stacks;
    }

    // ---- C2S ------------------------------------------------------------

    /** First packet a client sends; carries its display name. */
    public record LoginRequest(String username) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeUTF(username);
        }

        public static LoginRequest read(DataInputStream in) throws IOException {
            return new LoginRequest(in.readUTF());
        }
    }

    /** Client's predicted player state, sent every tick it changes. */
    public record PlayerMove(double x, double y, double z, float yaw, float pitch,
                             boolean onGround) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeDouble(x);
            out.writeDouble(y);
            out.writeDouble(z);
            out.writeFloat(yaw);
            out.writeFloat(pitch);
            out.writeBoolean(onGround);
        }

        public static PlayerMove read(DataInputStream in) throws IOException {
            return new PlayerMove(in.readDouble(), in.readDouble(), in.readDouble(),
                    in.readFloat(), in.readFloat(), in.readBoolean());
        }
    }

    /** Request to break the block at these coords; server validates. */
    public record BlockBreak(int x, int y, int z) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(x);
            out.writeInt(y);
            out.writeInt(z);
        }

        public static BlockBreak read(DataInputStream in) throws IOException {
            return new BlockBreak(in.readInt(), in.readInt(), in.readInt());
        }
    }

    /** Request to place {@code blockId} at these coords; server validates. */
    public record BlockPlace(int x, int y, int z, int blockId) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(x);
            out.writeInt(y);
            out.writeInt(z);
            out.writeInt(blockId);
        }

        public static BlockPlace read(DataInputStream in) throws IOException {
            return new BlockPlace(in.readInt(), in.readInt(), in.readInt(), in.readInt());
        }
    }

    /** Request to hit the mob with this server entity id. */
    public record Attack(int targetId) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(targetId);
        }

        public static Attack read(DataInputStream in) throws IOException {
            return new Attack(in.readInt());
        }
    }

    /** A chat line. Client sends raw text; server rebroadcasts it prefixed. */
    public record Chat(String message) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeUTF(message);
        }

        public static Chat read(DataInputStream in) throws IOException {
            return new Chat(in.readUTF());
        }
    }

    /**
     * Player skin sync (both directions): a client sends its skin on login and
     * whenever it saves a new one; the server rebroadcasts each player's skin to
     * everyone else. {@code pngBytes} is a 64x64 RGBA PNG (always under 8 KB).
     */
    public record Skin(String username, boolean slimModel, byte[] pngBytes) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeUTF(username);
            out.writeBoolean(slimModel);
            writeBytes(out, pngBytes);
        }

        public static Skin read(DataInputStream in) throws IOException {
            return new Skin(in.readUTF(), in.readBoolean(), readBytes(in));
        }
    }

    // ---- S2C ------------------------------------------------------------

    /** Accepts a login: assigns the player's entity id and initial state. */
    public record LoginSuccess(int entityId, long seed, String dimension, long time,
                               double x, double y, double z, float yaw, float pitch,
                               int health) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(entityId);
            out.writeLong(seed);
            out.writeUTF(dimension);
            out.writeLong(time);
            out.writeDouble(x);
            out.writeDouble(y);
            out.writeDouble(z);
            out.writeFloat(yaw);
            out.writeFloat(pitch);
            out.writeInt(health);
        }

        public static LoginSuccess read(DataInputStream in) throws IOException {
            return new LoginSuccess(in.readInt(), in.readLong(), in.readUTF(), in.readLong(),
                    in.readDouble(), in.readDouble(), in.readDouble(),
                    in.readFloat(), in.readFloat(), in.readInt());
        }
    }

    /** A full chunk's blocks and metadata, streamed as the player approaches. */
    public record ChunkData(int chunkX, int chunkZ, byte[] blocks, byte[] meta) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(chunkX);
            out.writeInt(chunkZ);
            writeBytes(out, blocks);
            writeBytes(out, meta);
        }

        public static ChunkData read(DataInputStream in) throws IOException {
            return new ChunkData(in.readInt(), in.readInt(), readBytes(in), readBytes(in));
        }
    }

    /** Tells the client to drop a chunk that left its view. */
    public record ChunkUnload(int chunkX, int chunkZ) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(chunkX);
            out.writeInt(chunkZ);
        }

        public static ChunkUnload read(DataInputStream in) throws IOException {
            return new ChunkUnload(in.readInt(), in.readInt());
        }
    }

    /** Authoritative single-block update, broadcast to everyone in range. */
    public record BlockChange(int x, int y, int z, int blockId, int meta) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(x);
            out.writeInt(y);
            out.writeInt(z);
            out.writeInt(blockId);
            out.writeInt(meta);
        }

        public static BlockChange read(DataInputStream in) throws IOException {
            return new BlockChange(in.readInt(), in.readInt(), in.readInt(),
                    in.readInt(), in.readInt());
        }
    }

    /** Spawns another player's avatar on the client. */
    public record SpawnPlayer(int entityId, String name, double x, double y, double z,
                              float yaw, float pitch) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(entityId);
            out.writeUTF(name);
            out.writeDouble(x);
            out.writeDouble(y);
            out.writeDouble(z);
            out.writeFloat(yaw);
            out.writeFloat(pitch);
        }

        public static SpawnPlayer read(DataInputStream in) throws IOException {
            return new SpawnPlayer(in.readInt(), in.readUTF(), in.readDouble(), in.readDouble(),
                    in.readDouble(), in.readFloat(), in.readFloat());
        }
    }

    /** Spawns a mob (type per {@link MobType#ordinal()}) on the client. */
    public record SpawnMob(int entityId, int mobType, double x, double y, double z,
                           float yaw) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(entityId);
            out.writeInt(mobType);
            out.writeDouble(x);
            out.writeDouble(y);
            out.writeDouble(z);
            out.writeFloat(yaw);
        }

        public static SpawnMob read(DataInputStream in) throws IOException {
            return new SpawnMob(in.readInt(), in.readInt(), in.readDouble(), in.readDouble(),
                    in.readDouble(), in.readFloat());
        }
    }

    /** Position/orientation update for any networked entity (player or mob). */
    public record EntityMove(int entityId, double x, double y, double z,
                             float yaw, float headYaw, float pitch) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(entityId);
            out.writeDouble(x);
            out.writeDouble(y);
            out.writeDouble(z);
            out.writeFloat(yaw);
            out.writeFloat(headYaw);
            out.writeFloat(pitch);
        }

        public static EntityMove read(DataInputStream in) throws IOException {
            return new EntityMove(in.readInt(), in.readDouble(), in.readDouble(), in.readDouble(),
                    in.readFloat(), in.readFloat(), in.readFloat());
        }
    }

    /** Removes a networked entity (despawn, death, or out of range). */
    public record EntityDestroy(int entityId) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(entityId);
        }

        public static EntityDestroy read(DataInputStream in) throws IOException {
            return new EntityDestroy(in.readInt());
        }
    }

    /** Server-authoritative health for the receiving player's own avatar. */
    public record Health(int health) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(health);
        }

        public static Health read(DataInputStream in) throws IOException {
            return new Health(in.readInt());
        }
    }

    /** World time tick, so clients share the day/night cycle. */
    public record Time(long time) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeLong(time);
        }

        public static Time read(DataInputStream in) throws IOException {
            return new Time(in.readLong());
        }
    }

    /**
     * Authoritative weather snapshot: the state ordinal plus the lerped rain and
     * thunder strengths, so a joining or resyncing client matches the server.
     */
    public record Weather(int state, int duration, float rainStrength,
                          float thunderStrength) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(state);
            out.writeInt(duration);
            out.writeFloat(rainStrength);
            out.writeFloat(thunderStrength);
        }

        public static Weather read(DataInputStream in) throws IOException {
            return new Weather(in.readInt(), in.readInt(), in.readFloat(), in.readFloat());
        }
    }

    // ---- inventory (Feature 2) -----------------------------------------

    /** C2S: a click in an open window; the cursor the client held going in. */
    public record SlotClick(int windowId, int slotIndex, int button, int clickType,
                            ItemStack cursor) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(windowId);
            out.writeInt(slotIndex);
            out.writeInt(button);
            out.writeInt(clickType);
            writeStack(out, cursor);
        }

        public static SlotClick read(DataInputStream in) throws IOException {
            return new SlotClick(in.readInt(), in.readInt(), in.readInt(), in.readInt(),
                    readStack(in));
        }
    }

    /** C2S: drop the cursor (or one item from it) into the world. */
    public record DropItem(boolean fullStack) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeBoolean(fullStack);
        }

        public static DropItem read(DataInputStream in) throws IOException {
            return new DropItem(in.readBoolean());
        }
    }

    /** C2S: the player's currently selected hotbar slot and the item in it. */
    public record HeldItem(int slot, ItemStack item) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(slot);
            writeStack(out, item);
        }

        public static HeldItem read(DataInputStream in) throws IOException {
            return new HeldItem(in.readInt(), readStack(in));
        }
    }

    /** S2C: authoritative new contents of one window slot. */
    public record SlotUpdate(int windowId, int slotIndex, ItemStack contents) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(windowId);
            out.writeInt(slotIndex);
            writeStack(out, contents);
        }

        public static SlotUpdate read(DataInputStream in) throws IOException {
            return new SlotUpdate(in.readInt(), in.readInt(), readStack(in));
        }
    }

    /** S2C: the full contents of a window (sent on open / login). */
    public record InventoryFull(int windowId, ItemStack[] slots) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(windowId);
            writeStacks(out, slots);
        }

        public static InventoryFull read(DataInputStream in) throws IOException {
            return new InventoryFull(in.readInt(), readStacks(in));
        }
    }

    /** S2C: the authoritative item now riding the player's cursor. */
    public record CursorItem(ItemStack cursor) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            writeStack(out, cursor);
        }

        public static CursorItem read(DataInputStream in) throws IOException {
            return new CursorItem(readStack(in));
        }
    }

    /** S2C: another player's held slot and item, for first-person hand render. */
    public record EntityHeld(int entityId, int slot, ItemStack item) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(entityId);
            out.writeInt(slot);
            writeStack(out, item);
        }

        public static EntityHeld read(DataInputStream in) throws IOException {
            return new EntityHeld(in.readInt(), in.readInt(), readStack(in));
        }
    }

    /** Sent just before the server closes a connection. */
    public record Disconnect(String reason) implements Packet {
        public void write(DataOutputStream out) throws IOException {
            out.writeUTF(reason);
        }

        public static Disconnect read(DataInputStream in) throws IOException {
            return new Disconnect(in.readUTF());
        }
    }
}
