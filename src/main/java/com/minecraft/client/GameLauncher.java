package com.minecraft.client;

import com.minecraft.mod.ModLoader;
import com.minecraft.world.Dimension;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;

import java.nio.IntBuffer;
import java.nio.file.Path;

import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MAJOR;
import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MINOR;
import static org.lwjgl.glfw.GLFW.GLFW_FALSE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_CORE_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_FORWARD_COMPAT;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_RESIZABLE;
import static org.lwjgl.glfw.GLFW.GLFW_TRUE;
import static org.lwjgl.glfw.GLFW.GLFW_VISIBLE;
import static org.lwjgl.glfw.GLFW.glfwCreateWindow;
import static org.lwjgl.glfw.GLFW.glfwDefaultWindowHints;
import static org.lwjgl.glfw.GLFW.glfwDestroyWindow;
import static org.lwjgl.glfw.GLFW.glfwGetFramebufferSize;
import static org.lwjgl.glfw.GLFW.glfwInit;
import static org.lwjgl.glfw.GLFW.glfwMakeContextCurrent;
import static org.lwjgl.glfw.GLFW.glfwSetWindowShouldClose;
import static org.lwjgl.glfw.GLFW.glfwShowWindow;
import static org.lwjgl.glfw.GLFW.glfwSwapInterval;
import static org.lwjgl.glfw.GLFW.glfwTerminate;
import static org.lwjgl.glfw.GLFW.glfwWindowHint;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * Boots the <em>real</em> game inside the host JVM for the mod creator's
 * in-editor emulator. Unlike {@link com.minecraft.Main}, the game runs on a
 * dedicated background thread (created inside a caller-supplied
 * {@link ThreadGroup} so the creator can route the game's {@code System.out} to
 * its console) and its window is sized to the editor's request.
 *
 * <p>True reparenting of the GLFW window into the editor's AWT canvas needs the
 * {@code lwjgl3-awt} / JAWT bindings, which this project does not depend on, so
 * the emulator window is a top-level GLFW window owned by the game thread. Every
 * other guarantee the emulator needs holds: it is the same JVM, so the mod
 * loader, hot-reload flag and registries are shared with the editor.
 *
 * <p>GLFW global state (init/terminate, the error callback) is touched only
 * under {@link #GLFW_LOCK}; the creator only ever runs one session at a time.
 */
public final class GameLauncher {

    private static final Object GLFW_LOCK = new Object();

    private GameLauncher() {
    }

    /** A running (or finished) emulator session. */
    public static final class Session {
        private final Thread thread;
        private volatile long window = NULL;
        private volatile boolean ready;
        private volatile boolean finished;
        private volatile Throwable error;

        private Session(Thread thread) {
            this.thread = thread;
        }

        /** True once the window exists and the game loop is running. */
        public boolean isReady() {
            return ready;
        }

        /** True while the game thread is alive. */
        public boolean isRunning() {
            return thread.isAlive();
        }

        /** The fatal error that ended the session, or null. */
        public Throwable error() {
            return error;
        }

        /** Asks the game loop to exit at its next iteration. */
        public void stop() {
            long w = window;
            if (w != NULL) {
                glfwSetWindowShouldClose(w, true);
            }
        }

        /** Stops the game and waits up to {@code timeoutMs} for the thread to die. */
        public void stopAndJoin(long timeoutMs) {
            stop();
            try {
                thread.join(timeoutMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (thread.isAlive()) {
                thread.interrupt();
            }
        }
    }

    /**
     * Launches the game embedded for the editor.
     *
     * @param modsDir the temp mods dir the creator wrote the compiled mod jar to
     * @param width   initial window width
     * @param height  initial window height
     * @param seed    world seed
     * @param group   thread group the game thread is created in (so the creator's
     *                {@code ConsoleStream} can attribute the game's output)
     * @return a handle for polling/stopping the session
     */
    public static Session launchEmbedded(Path modsDir, int width, int height, long seed,
                                         ThreadGroup group) {
        ThreadGroup tg = group != null ? group : Thread.currentThread().getThreadGroup();
        Session[] holder = new Session[1];
        Thread t = new Thread(tg, () -> runGame(holder[0], modsDir, width, height, seed),
                "mc-emulator");
        t.setDaemon(true);
        Session session = new Session(t);
        holder[0] = session;
        t.start();
        return session;
    }

    private static void runGame(Session session, Path modsDir, int width, int height, long seed) {
        synchronized (GLFW_LOCK) {
            GLFWErrorCallback errorCallback = GLFWErrorCallback.createPrint(System.err).set();
            long window = NULL;
            try {
                if (modsDir != null) {
                    ModLoader.setModsDir(modsDir);
                }
                if (!glfwInit()) {
                    throw new IllegalStateException("Unable to initialize GLFW for the emulator");
                }
                glfwDefaultWindowHints();
                glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
                glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
                glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
                glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);
                glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
                glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);

                window = glfwCreateWindow(Math.max(1, width), Math.max(1, height),
                        "Minecraft Classic — Mod Emulator", NULL, NULL);
                if (window == NULL) {
                    throw new IllegalStateException("Failed to create the emulator window");
                }
                session.window = window;

                glfwMakeContextCurrent(window);
                glfwSwapInterval(1);
                GL.createCapabilities();
                glfwShowWindow(window);

                int fbWidth;
                int fbHeight;
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    IntBuffer w = stack.mallocInt(1);
                    IntBuffer h = stack.mallocInt(1);
                    glfwGetFramebufferSize(window, w, h);
                    fbWidth = w.get(0);
                    fbHeight = h.get(0);
                }

                System.out.println("[INFO] Emulator booting (seed " + seed + ", mods " + modsDir + ")");
                session.ready = true;
                new Game(window, fbWidth, fbHeight, seed, 0, -1, Dimension.OVERWORLD,
                        null, false, false, null, "Modder").run();
            } catch (Throwable t) {
                session.error = t;
                System.err.println("[ERROR] Emulator crashed: " + t);
                t.printStackTrace();
            } finally {
                if (window != NULL) {
                    glfwDestroyWindow(window);
                }
                glfwTerminate();
                if (errorCallback != null) {
                    errorCallback.free();
                }
                session.ready = false;
                session.finished = true;
            }
        }
    }
}
