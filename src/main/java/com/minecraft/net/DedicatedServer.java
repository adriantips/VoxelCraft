package com.minecraft.net;

import java.io.IOException;

/**
 * Headless server entry point. Boots a {@link Server}, binds the listening
 * socket and runs the blocking tick loop until the process is stopped. No GL or
 * audio is touched, so it runs fine on a server with no display.
 */
public final class DedicatedServer {

    private DedicatedServer() {
    }

    public static void run(long seed, int port) {
        // Load server-side mods (block/item/recipe/event registrations) headless.
        com.minecraft.mod.ModLoader.scan();
        Server server = new Server(seed);
        try {
            server.bind(port);
        } catch (IOException e) {
            System.err.println("Failed to bind port " + port + ": " + e.getMessage());
            System.exit(1);
            return;
        }
        System.out.println("Minecraft Classic server listening on port " + server.port()
                + " (seed " + seed + "). Ctrl+C to stop.");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Stopping server...");
            server.stop();
        }));
        server.run();
    }
}
