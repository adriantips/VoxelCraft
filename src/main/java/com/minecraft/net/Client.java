package com.minecraft.net;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Client-side network endpoint. Connects, performs the login handshake, then
 * runs a background reader thread that drops every inbound packet into a queue
 * the game loop drains each tick. Outbound sends are fire-and-forget; a dropped
 * connection sets {@link #isConnected()} false rather than throwing into the
 * render loop.
 */
public final class Client {

    private final Connection connection;
    private final Packets.LoginSuccess login;
    private final Queue<Packet> inbound = new ConcurrentLinkedQueue<>();
    private volatile boolean connected = true;
    private volatile String disconnectReason;

    private Client(Connection connection, Packets.LoginSuccess login) {
        this.connection = connection;
        this.login = login;
        Thread reader = new Thread(this::readLoop, "mc-net-reader");
        reader.setDaemon(true);
        reader.start();
    }

    /**
     * Opens a TCP connection, sends the login and blocks for the server's
     * {@link Packets.LoginSuccess}. Throws on refusal or any I/O failure.
     */
    public static Client connect(String host, int port, String username) throws IOException {
        Socket socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), 10_000);
        socket.setTcpNoDelay(true);
        Connection connection = new Connection(socket);
        connection.send(new Packets.LoginRequest(username));
        Packet first = connection.receive();
        if (first instanceof Packets.LoginSuccess success) {
            return new Client(connection, success);
        }
        connection.close();
        String reason = first instanceof Packets.Disconnect d ? d.reason() : "Unexpected reply";
        throw new IOException("Login rejected: " + reason);
    }

    private void readLoop() {
        try {
            while (connected) {
                Packet packet = connection.receive();
                if (packet instanceof Packets.Disconnect disconnect) {
                    disconnectReason = disconnect.reason();
                    connected = false;
                    break;
                }
                inbound.add(packet);
            }
        } catch (IOException e) {
            disconnectReason = "Connection lost";
            connected = false;
        }
    }

    public Packets.LoginSuccess login() {
        return login;
    }

    /** Returns the next received packet, or null if none are queued. */
    public Packet poll() {
        return inbound.poll();
    }

    public boolean isConnected() {
        return connected;
    }

    public String disconnectReason() {
        return disconnectReason;
    }

    /** Sends a packet; silently marks disconnected on failure. */
    public void send(Packet packet) {
        if (!connected) {
            return;
        }
        try {
            connection.send(packet);
        } catch (IOException e) {
            connected = false;
            disconnectReason = "Connection lost";
        }
    }

    public void close() {
        connected = false;
        connection.close();
    }
}
