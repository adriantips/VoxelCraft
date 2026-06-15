package com.minecraft.net;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.Closeable;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;

/**
 * A framed packet pipe over any byte streams. Backed by a TCP socket in real
 * play, but constructible from raw streams (piped or in-memory) so the protocol
 * and server logic can be exercised in tests without sockets. Sends are
 * synchronized so frames from different threads never interleave; reads are
 * expected to come from a single reader thread.
 */
public final class Connection implements Closeable {

    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;
    private volatile boolean closed;

    public Connection(Socket socket) throws IOException {
        this(socket, socket.getInputStream(), socket.getOutputStream());
    }

    public Connection(InputStream input, OutputStream output) {
        this(null, input, output);
    }

    private Connection(Socket socket, InputStream input, OutputStream output) {
        this.socket = socket;
        this.in = new DataInputStream(new BufferedInputStream(input));
        this.out = new DataOutputStream(new BufferedOutputStream(output));
    }

    /** Sends one packet, flushing immediately. Thread-safe. */
    public void send(Packet packet) throws IOException {
        synchronized (out) {
            Protocol.write(out, packet);
        }
    }

    /** Blocks for the next packet. Throws on EOF or a corrupt frame. */
    public Packet receive() throws IOException {
        return Protocol.read(in);
    }

    public boolean isClosed() {
        return closed;
    }

    @Override
    public void close() {
        closed = true;
        try {
            if (socket != null) {
                socket.close();
            } else {
                in.close();
                out.close();
            }
        } catch (IOException ignored) {
            // Closing is best-effort; the peer will see EOF regardless.
        }
    }
}
