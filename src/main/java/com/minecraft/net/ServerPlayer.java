package com.minecraft.net;

import com.minecraft.entity.Player;
import com.minecraft.item.ItemStack;

import java.util.HashSet;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Server-side view of one connected client: its authoritative {@link Player}
 * mirror, the connection, and the per-client bookkeeping the server needs to
 * stream only what this client should see (which chunks and entities it already
 * knows about). Inbound packets are queued by the reader thread and drained on
 * the tick thread, so all game-state mutation stays single-threaded.
 */
public final class ServerPlayer {

    public final int entityId;
    public final String name;
    final Connection connection;
    public final Player player;

    /** Chunk keys already streamed to this client. */
    final Set<Long> sentChunks = new HashSet<>();
    /** Entity ids this client has been told to spawn. */
    final Set<Integer> knownEntities = new HashSet<>();
    /** Packets read off the wire, awaiting processing on the tick thread. */
    final Queue<Packet> inbound = new ConcurrentLinkedQueue<>();

    /** Authoritative inventory and cursor for this player. */
    final ServerInventory inv = new ServerInventory();
    /** Selected hotbar slot and the item in it, mirrored for other clients. */
    int heldSlot;
    ItemStack heldItem = ItemStack.empty();

    /** Canonical skin PNG bytes and slim flag, distributed to other clients. */
    byte[] skinBytes;
    boolean slim;

    volatile boolean alive = true;
    /** Last health value pushed, so we only send on change. */
    int lastSentHealth = Integer.MIN_VALUE;

    ServerPlayer(int entityId, String name, Connection connection, Player player) {
        this.entityId = entityId;
        this.name = name;
        this.connection = connection;
        this.player = player;
    }

    /** Sends a packet, marking the client dead if the socket has failed. */
    void send(Packet packet) {
        if (!alive) {
            return;
        }
        try {
            connection.send(packet);
        } catch (Exception e) {
            alive = false;
        }
    }
}
