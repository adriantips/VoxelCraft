package com.minecraft;

import com.minecraft.client.Game;
import com.minecraft.world.Dimension;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;

import java.nio.IntBuffer;
import java.util.Random;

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
import static org.lwjgl.glfw.GLFW.glfwGetPrimaryMonitor;
import static org.lwjgl.glfw.GLFW.glfwGetVideoMode;
import static org.lwjgl.glfw.GLFW.glfwInit;
import static org.lwjgl.glfw.GLFW.glfwMakeContextCurrent;
import static org.lwjgl.glfw.GLFW.glfwSetWindowPos;
import static org.lwjgl.glfw.GLFW.glfwShowWindow;
import static org.lwjgl.glfw.GLFW.glfwSwapInterval;
import static org.lwjgl.glfw.GLFW.glfwTerminate;
import static org.lwjgl.glfw.GLFW.glfwWindowHint;
import static org.lwjgl.system.MemoryUtil.NULL;

public class Main {

    public static void main(String[] args) {
        int width = 1280;
        int height = 720;
        boolean fullscreen = false;
        String username = "Player";
        Long seed = null;
        int maxFrames = 0;
        long startTime = -1;
        Dimension startDimension = Dimension.OVERWORLD;
        String worldSlot = null;
        boolean menuSmoke = false;
        boolean editorSmoke = false;
        boolean serverMode = false;
        boolean embedded = false;
        int port = 25565;
        String connect = null;
        String modsDirArg = null;

        try {
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--seed" -> seed = parseSeed(argValue(args, ++i, "--seed"));
                    case "--width" -> width = Integer.parseInt(argValue(args, ++i, "--width"));
                    case "--height" -> height = Integer.parseInt(argValue(args, ++i, "--height"));
                    case "--fullscreen" -> fullscreen = true;
                    case "--username" -> username = argValue(args, ++i, "--username");
                    case "--frames" -> maxFrames = Integer.parseInt(argValue(args, ++i, "--frames"));
                    case "--time" -> startTime = Long.parseLong(argValue(args, ++i, "--time"));
                    case "--dim" -> startDimension = parseDimension(argValue(args, ++i, "--dim"));
                    case "--world" -> worldSlot = argValue(args, ++i, "--world");
                    case "--menu" -> menuSmoke = true;
                    case "--skineditor" -> editorSmoke = true;
                    case "--server" -> serverMode = true;
                    case "--port" -> port = Integer.parseInt(argValue(args, ++i, "--port"));
                    case "--connect" -> connect = argValue(args, ++i, "--connect");
                    case "--embedded" -> embedded = true;
                    case "--mods" -> modsDirArg = argValue(args, ++i, "--mods");
                    default -> exitWithUsage("Unknown argument: " + args[i]);
                }
            }
        } catch (NumberFormatException e) {
            exitWithUsage("Not a number: " + e.getMessage());
        }
        if (seed == null) {
            seed = new Random().nextLong();
        }
        // Embedded/emulator launch may point the loader at a temp mods dir.
        if (modsDirArg != null) {
            com.minecraft.mod.ModLoader.setModsDir(java.nio.file.Paths.get(modsDirArg));
        }

        // Headless dedicated server: no window, no GL, no audio.
        if (serverMode) {
            com.minecraft.net.DedicatedServer.run(seed, port);
            return;
        }

        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit()) {
            throw new IllegalStateException("Unable to initialize GLFW");
        }

        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        // Borderless when launched as an embedded emulator child window.
        if (embedded) {
            glfwWindowHint(org.lwjgl.glfw.GLFW.GLFW_DECORATED, GLFW_FALSE);
        }

        long monitor = NULL;
        if (fullscreen) {
            monitor = glfwGetPrimaryMonitor();
            GLFWVidMode mode = glfwGetVideoMode(monitor);
            if (mode != null) {
                width = mode.width();
                height = mode.height();
            }
        }

        long window = glfwCreateWindow(width, height, "Minecraft Classic", monitor, NULL);
        if (window == NULL) {
            glfwTerminate();
            throw new IllegalStateException("Failed to create GLFW window");
        }

        if (!fullscreen) {
            GLFWVidMode mode = glfwGetVideoMode(glfwGetPrimaryMonitor());
            if (mode != null) {
                glfwSetWindowPos(window, (mode.width() - width) / 2, (mode.height() - height) / 2);
            }
        }

        glfwMakeContextCurrent(window);
        glfwSwapInterval(1);
        GL.createCapabilities();
        glfwShowWindow(window);

        // Framebuffer size can differ from window size (HiDPI displays).
        int fbWidth;
        int fbHeight;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            glfwGetFramebufferSize(window, w, h);
            fbWidth = w.get(0);
            fbHeight = h.get(0);
        }

        System.out.println("Welcome, " + username + "!");
        try {
            new Game(window, fbWidth, fbHeight, seed, maxFrames, startTime, startDimension,
                    worldSlot, menuSmoke, editorSmoke, connect, username).run();
        } finally {
            glfwDestroyWindow(window);
            glfwTerminate();
        }
    }

    private static String argValue(String[] args, int index, String flag) {
        if (index >= args.length) {
            exitWithUsage("Missing value for " + flag);
        }
        return args[index];
    }

    private static void exitWithUsage(String error) {
        System.err.println(error);
        System.err.println("Usage: java -jar minecraft-classic.jar [--seed <seed>] "
                + "[--width <px>] [--height <px>] [--fullscreen] [--username <name>]\n"
                + "  Server:  java -jar minecraft-classic.jar --server [--port <n>] [--seed <seed>]\n"
                + "  Connect: java -jar minecraft-classic.jar --connect <host[:port]> [--username <name>]");
        System.exit(1);
    }

    private static Dimension parseDimension(String value) {
        return switch (value.toLowerCase()) {
            case "nether" -> Dimension.NETHER;
            case "end" -> Dimension.END;
            default -> Dimension.OVERWORLD;
        };
    }

    private static long parseSeed(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return value.hashCode();
        }
    }
}
