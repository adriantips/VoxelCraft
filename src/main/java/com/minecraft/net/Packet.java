package com.minecraft.net;

import java.io.DataOutputStream;
import java.io.IOException;

/**
 * One message on the wire. Every packet knows how to serialize its own body;
 * the leading id byte and length frame are handled by {@link Protocol}. The
 * matching {@code read(DataInputStream)} factory lives as a static method on
 * each implementing record and is wired into the {@link Protocol} registry.
 */
public interface Packet {

    /** Writes this packet's body (everything after the id byte). */
    void write(DataOutputStream out) throws IOException;
}
