package com.minecraft.world;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A minimal NBT-like tagged compound: a string-keyed map of typed values
 * (byte, int, long, float, double, string, byte[], int[], nested compounds and
 * lists of compounds). Reads and writes itself to a {@link DataOutput} stream
 * with a one-byte type tag per entry, terminated by an END tag. This is the
 * on-disk representation for chunks, the player and world metadata.
 */
public class NbtCompound {

    private static final byte END = 0;
    private static final byte BYTE = 1;
    private static final byte INT = 2;
    private static final byte LONG = 3;
    private static final byte FLOAT = 4;
    private static final byte DOUBLE = 5;
    private static final byte STRING = 6;
    private static final byte BYTE_ARRAY = 7;
    private static final byte INT_ARRAY = 8;
    private static final byte COMPOUND = 9;
    private static final byte LIST = 10;

    private final Map<String, Object> values = new LinkedHashMap<>();

    public void putByte(String key, int value) {
        values.put(key, (byte) value);
    }

    public void putInt(String key, int value) {
        values.put(key, value);
    }

    public void putLong(String key, long value) {
        values.put(key, value);
    }

    public void putFloat(String key, float value) {
        values.put(key, value);
    }

    public void putDouble(String key, double value) {
        values.put(key, value);
    }

    public void putString(String key, String value) {
        values.put(key, value);
    }

    public void putByteArray(String key, byte[] value) {
        values.put(key, value);
    }

    public void putIntArray(String key, int[] value) {
        values.put(key, value);
    }

    public void putCompound(String key, NbtCompound value) {
        values.put(key, value);
    }

    public void putList(String key, List<NbtCompound> value) {
        values.put(key, value);
    }

    public boolean contains(String key) {
        return values.containsKey(key);
    }

    public int getByte(String key) {
        Object v = values.get(key);
        return v instanceof Byte b ? b : 0;
    }

    public int getInt(String key) {
        Object v = values.get(key);
        return v instanceof Integer i ? i : 0;
    }

    public long getLong(String key) {
        Object v = values.get(key);
        return v instanceof Long l ? l : 0L;
    }

    public float getFloat(String key) {
        Object v = values.get(key);
        return v instanceof Float f ? f : 0f;
    }

    public double getDouble(String key) {
        Object v = values.get(key);
        return v instanceof Double d ? d : 0d;
    }

    public String getString(String key) {
        Object v = values.get(key);
        return v instanceof String s ? s : "";
    }

    public byte[] getByteArray(String key) {
        Object v = values.get(key);
        return v instanceof byte[] b ? b : new byte[0];
    }

    public int[] getIntArray(String key) {
        Object v = values.get(key);
        return v instanceof int[] a ? a : new int[0];
    }

    public NbtCompound getCompound(String key) {
        Object v = values.get(key);
        return v instanceof NbtCompound c ? c : new NbtCompound();
    }

    @SuppressWarnings("unchecked")
    public List<NbtCompound> getList(String key) {
        Object v = values.get(key);
        return v instanceof List<?> l ? (List<NbtCompound>) l : new ArrayList<>();
    }

    public void write(DataOutput out) throws IOException {
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            Object value = entry.getValue();
            byte type = typeOf(value);
            out.writeByte(type);
            out.writeUTF(entry.getKey());
            writeValue(out, type, value);
        }
        out.writeByte(END);
    }

    public static NbtCompound read(DataInput in) throws IOException {
        NbtCompound compound = new NbtCompound();
        while (true) {
            byte type = in.readByte();
            if (type == END) {
                break;
            }
            String key = in.readUTF();
            compound.values.put(key, readValue(in, type));
        }
        return compound;
    }

    private static byte typeOf(Object value) {
        if (value instanceof Byte) return BYTE;
        if (value instanceof Integer) return INT;
        if (value instanceof Long) return LONG;
        if (value instanceof Float) return FLOAT;
        if (value instanceof Double) return DOUBLE;
        if (value instanceof String) return STRING;
        if (value instanceof byte[]) return BYTE_ARRAY;
        if (value instanceof int[]) return INT_ARRAY;
        if (value instanceof NbtCompound) return COMPOUND;
        if (value instanceof List<?>) return LIST;
        throw new IllegalArgumentException("Unsupported tag: " + value);
    }

    private static void writeValue(DataOutput out, byte type, Object value) throws IOException {
        switch (type) {
            case BYTE -> out.writeByte((Byte) value);
            case INT -> out.writeInt((Integer) value);
            case LONG -> out.writeLong((Long) value);
            case FLOAT -> out.writeFloat((Float) value);
            case DOUBLE -> out.writeDouble((Double) value);
            case STRING -> out.writeUTF((String) value);
            case BYTE_ARRAY -> {
                byte[] array = (byte[]) value;
                out.writeInt(array.length);
                out.write(array);
            }
            case INT_ARRAY -> {
                int[] array = (int[]) value;
                out.writeInt(array.length);
                for (int v : array) {
                    out.writeInt(v);
                }
            }
            case COMPOUND -> ((NbtCompound) value).write(out);
            case LIST -> {
                @SuppressWarnings("unchecked")
                List<NbtCompound> list = (List<NbtCompound>) value;
                out.writeInt(list.size());
                for (NbtCompound c : list) {
                    c.write(out);
                }
            }
            default -> throw new IllegalArgumentException("Unsupported tag: " + type);
        }
    }

    private static Object readValue(DataInput in, byte type) throws IOException {
        return switch (type) {
            case BYTE -> in.readByte();
            case INT -> in.readInt();
            case LONG -> in.readLong();
            case FLOAT -> in.readFloat();
            case DOUBLE -> in.readDouble();
            case STRING -> in.readUTF();
            case BYTE_ARRAY -> {
                byte[] array = new byte[in.readInt()];
                in.readFully(array);
                yield array;
            }
            case INT_ARRAY -> {
                int[] array = new int[in.readInt()];
                for (int i = 0; i < array.length; i++) {
                    array[i] = in.readInt();
                }
                yield array;
            }
            case COMPOUND -> read(in);
            case LIST -> {
                int size = in.readInt();
                List<NbtCompound> list = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    list.add(read(in));
                }
                yield list;
            }
            default -> throw new IllegalArgumentException("Unsupported tag: " + type);
        };
    }
}
