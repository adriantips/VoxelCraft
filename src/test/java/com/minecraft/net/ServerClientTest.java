package com.minecraft.net;

import com.minecraft.item.ClickType;
import com.minecraft.item.ItemStack;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.Dimension;
import com.minecraft.world.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end loopback test over real TCP sockets: a client logs in, receives
 * streamed chunks, and a placed block round-trips back as an authoritative
 * {@code BlockChange}. Exercises the whole stack (Protocol, Connection, Server
 * tick loop, Client reader thread) the way the game wires it together.
 */
class ServerClientTest {

    private static final long SEED = 1234L;

    private Server server;
    private Thread serverThread;
    private Client client;

    @BeforeEach
    void startServer() throws Exception {
        server = new Server(new World(SEED, Dimension.OVERWORLD), SEED, 2);
        server.bind(0);
        serverThread = new Thread(server::run, "test-server");
        serverThread.setDaemon(true);
        serverThread.start();
    }

    @AfterEach
    void stopServer() {
        if (client != null) {
            client.close();
        }
        if (server != null) {
            server.stop();
        }
    }

    private Packet pollUntil(Predicate<Packet> match, long millis) throws InterruptedException {
        long deadline = System.currentTimeMillis() + millis;
        while (System.currentTimeMillis() < deadline) {
            Packet packet = client.poll();
            if (packet != null && match.test(packet)) {
                return packet;
            }
            if (packet == null) {
                Thread.sleep(5);
            }
        }
        return null;
    }

    @Test
    @Timeout(15)
    void loginStreamsChunksAndEchoesBlockChange() throws Exception {
        client = Client.connect("127.0.0.1", server.port(), "Tester");
        assertTrue(client.login().entityId() > 0, "server should assign an entity id");
        assertTrue(client.isConnected());

        // Chunks stream automatically once we're in.
        Packet chunk = pollUntil(p -> p instanceof Packets.ChunkData, 5000);
        assertNotNull(chunk, "expected at least one ChunkData after login");

        // Place a stone block in the air column directly above spawn.
        int ground = server.world().topSolidY(8, 8);
        int px = 8;
        int py = ground + 3;
        int pz = 8;
        client.send(new Packets.BlockPlace(px, py, pz, BlockRegistry.STONE));

        Packets.BlockChange change = (Packets.BlockChange) pollUntil(
                p -> p instanceof Packets.BlockChange bc
                        && bc.x() == px && bc.y() == py && bc.z() == pz,
                5000);
        assertNotNull(change, "expected a BlockChange echo for the placed block");
        assertTrue(change.blockId() == BlockRegistry.STONE,
                "server should confirm the stone placement");

        // The authoritative world reflects the edit.
        assertTrue(server.world().getBlockId(px, py, pz) == BlockRegistry.STONE);
    }

    @Test
    @Timeout(15)
    void inventoryIsSentAndClicksAreAuthoritative() throws Exception {
        client = Client.connect("127.0.0.1", server.port(), "Inv");

        // The full inventory arrives as part of the login handshake.
        Packets.InventoryFull full = (Packets.InventoryFull) pollUntil(
                p -> p instanceof Packets.InventoryFull, 5000);
        assertNotNull(full, "client should receive its inventory on join");
        assertEquals(BlockRegistry.COBBLESTONE, full.slots()[0].id(),
                "the starter kit seeds cobblestone in slot 0");
        int count = full.slots()[0].count();

        // Left-click slot 0 with an empty cursor: the server picks the stack up.
        client.send(new Packets.SlotClick(0, 0, 0, ClickType.PICKUP.ordinal(), ItemStack.empty()));

        Packets.SlotUpdate update = (Packets.SlotUpdate) pollUntil(
                p -> p instanceof Packets.SlotUpdate su && su.slotIndex() == 0, 5000);
        assertNotNull(update, "expected an authoritative slot 0 update");
        assertTrue(update.contents().isEmpty(), "slot 0 is emptied by the pickup");

        Packets.CursorItem cursor = (Packets.CursorItem) pollUntil(
                p -> p instanceof Packets.CursorItem, 5000);
        assertNotNull(cursor, "expected the new cursor contents");
        assertEquals(BlockRegistry.COBBLESTONE, cursor.cursor().id());
        assertEquals(count, cursor.cursor().count(), "the whole stack is now on the cursor");
    }

    @Test
    @Timeout(15)
    void skinIsDistributedToOtherPlayers() throws Exception {
        client = Client.connect("127.0.0.1", server.port(), "First");
        assertNotNull(pollUntil(p -> p instanceof Packets.ChunkData, 5000));

        Client second = Client.connect("127.0.0.1", server.port(), "Second");
        try {
            byte[] png = com.minecraft.texture.SkinStorage.encode(
                    com.minecraft.texture.generated.PlayerSkin.defaultPixels());
            second.send(new Packets.Skin("Second", true, png));

            Packets.Skin skin = (Packets.Skin) pollUntil(
                    p -> p instanceof Packets.Skin sk && sk.username().equals("Second"), 5000);
            assertNotNull(skin, "first client should receive the second player's skin");
            assertTrue(skin.slimModel(), "the slim flag should survive the round trip");
            assertArrayEquals(png, skin.pngBytes(), "the skin bytes should be forwarded intact");
        } finally {
            second.close();
        }
    }

    @Test
    @Timeout(15)
    void oversizedSkinDisconnectsClient() throws Exception {
        client = Client.connect("127.0.0.1", server.port(), "Big");
        assertNotNull(pollUntil(p -> p instanceof Packets.ChunkData, 5000));

        client.send(new Packets.Skin("Big", false, new byte[20_000]));
        long deadline = System.currentTimeMillis() + 5000;
        while (client.isConnected() && System.currentTimeMillis() < deadline) {
            client.poll();
            Thread.sleep(5);
        }
        assertFalse(client.isConnected(), "server should drop a client sending an oversized skin");
    }

    @Test
    @Timeout(15)
    void secondPlayerIsSpawnedForTheFirst() throws Exception {
        client = Client.connect("127.0.0.1", server.port(), "First");
        assertNotNull(pollUntil(p -> p instanceof Packets.ChunkData, 5000));

        Client second = Client.connect("127.0.0.1", server.port(), "Second");
        try {
            // The first client should be told to spawn the second player's avatar.
            Packet spawn = pollUntil(p -> p instanceof Packets.SpawnPlayer sp
                    && sp.name().equals("Second"), 5000);
            assertNotNull(spawn, "first client should see the second player spawn");
        } finally {
            second.close();
        }
    }
}
