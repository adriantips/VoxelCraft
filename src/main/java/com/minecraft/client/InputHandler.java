package com.minecraft.client;

import static org.lwjgl.glfw.GLFW.GLFW_CURSOR;
import static org.lwjgl.glfw.GLFW.GLFW_CURSOR_DISABLED;
import static org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LAST;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LAST;
import static org.lwjgl.glfw.GLFW.GLFW_PRESS;
import static org.lwjgl.glfw.GLFW.GLFW_RAW_MOUSE_MOTION;
import static org.lwjgl.glfw.GLFW.GLFW_RELEASE;
import static org.lwjgl.glfw.GLFW.GLFW_REPEAT;
import static org.lwjgl.glfw.GLFW.GLFW_TRUE;
import static org.lwjgl.glfw.GLFW.glfwRawMouseMotionSupported;
import static org.lwjgl.glfw.GLFW.glfwSetCharCallback;
import static org.lwjgl.glfw.GLFW.glfwSetCursorPosCallback;
import static org.lwjgl.glfw.GLFW.glfwSetInputMode;
import static org.lwjgl.glfw.GLFW.glfwSetKeyCallback;
import static org.lwjgl.glfw.GLFW.glfwSetMouseButtonCallback;
import static org.lwjgl.glfw.GLFW.glfwSetScrollCallback;

/**
 * GLFW keyboard and mouse state. Press-edge events are tracked twice: once
 * consumed per render frame (UI keys) and once per game tick (gameplay).
 */
public class InputHandler {

    private final long window;

    private final boolean[] keys = new boolean[GLFW_KEY_LAST + 1];
    private final boolean[] keysPressedFrame = new boolean[GLFW_KEY_LAST + 1];
    private final boolean[] mouseButtons = new boolean[GLFW_MOUSE_BUTTON_LAST + 1];
    private final boolean[] mousePressedTick = new boolean[GLFW_MOUSE_BUTTON_LAST + 1];
    private final boolean[] mousePressedFrame = new boolean[GLFW_MOUSE_BUTTON_LAST + 1];

    private double mouseDeltaX;
    private double mouseDeltaY;
    private double lastMouseX;
    private double lastMouseY;
    private boolean firstMouseSample = true;
    private double scrollAccumulator;
    private boolean cursorCaptured;

    /** Text typed since the last consume, for GUI text fields. */
    private final StringBuilder typedChars = new StringBuilder();
    private int backspaceCount;

    public InputHandler(long window) {
        this.window = window;
        glfwSetKeyCallback(window, (w, key, scancode, action, mods) -> {
            if (key < 0 || key >= keys.length) {
                return;
            }
            if (action == GLFW_PRESS) {
                keys[key] = true;
                keysPressedFrame[key] = true;
            } else if (action == GLFW_RELEASE) {
                keys[key] = false;
            }
            if (key == GLFW_KEY_BACKSPACE && (action == GLFW_PRESS || action == GLFW_REPEAT)) {
                backspaceCount++;
            }
        });
        glfwSetCharCallback(window, (w, codepoint) -> {
            if (codepoint >= 32 && codepoint < 127) {
                typedChars.append((char) codepoint);
            }
        });
        glfwSetMouseButtonCallback(window, (w, button, action, mods) -> {
            if (button < 0 || button >= mouseButtons.length) {
                return;
            }
            if (action == GLFW_PRESS) {
                mouseButtons[button] = true;
                mousePressedTick[button] = true;
                mousePressedFrame[button] = true;
            } else if (action == GLFW_RELEASE) {
                mouseButtons[button] = false;
            }
        });
        glfwSetCursorPosCallback(window, (w, xpos, ypos) -> {
            if (firstMouseSample) {
                lastMouseX = xpos;
                lastMouseY = ypos;
                firstMouseSample = false;
            }
            if (cursorCaptured) {
                mouseDeltaX += xpos - lastMouseX;
                mouseDeltaY += ypos - lastMouseY;
            }
            lastMouseX = xpos;
            lastMouseY = ypos;
        });
        glfwSetScrollCallback(window, (w, xoffset, yoffset) -> scrollAccumulator += yoffset);
        captureCursor(true);
    }

    public void captureCursor(boolean capture) {
        cursorCaptured = capture;
        firstMouseSample = true;
        glfwSetInputMode(window, GLFW_CURSOR, capture ? GLFW_CURSOR_DISABLED : GLFW_CURSOR_NORMAL);
        if (capture && glfwRawMouseMotionSupported()) {
            glfwSetInputMode(window, GLFW_RAW_MOUSE_MOTION, GLFW_TRUE);
        }
    }

    public boolean isCursorCaptured() {
        return cursorCaptured;
    }

    public boolean isKeyDown(int key) {
        return key >= 0 && key < keys.length && keys[key];
    }

    /** True once per physical key press; consumed per render frame. */
    public boolean consumeKeyPress(int key) {
        if (key < 0 || key >= keysPressedFrame.length || !keysPressedFrame[key]) {
            return false;
        }
        keysPressedFrame[key] = false;
        return true;
    }

    public boolean isMouseDown(int button) {
        return button >= 0 && button < mouseButtons.length && mouseButtons[button];
    }

    /** True if the button was pressed since the last game tick. */
    public boolean wasMousePressed(int button) {
        return button >= 0 && button < mousePressedTick.length && mousePressedTick[button];
    }

    /** True once per physical button press; consumed per render frame (GUI clicks). */
    public boolean consumeMousePress(int button) {
        if (button < 0 || button >= mousePressedFrame.length || !mousePressedFrame[button]) {
            return false;
        }
        mousePressedFrame[button] = false;
        return true;
    }

    /** Current cursor x in window coordinates. */
    public double mouseX() {
        return lastMouseX;
    }

    /** Current cursor y in window coordinates. */
    public double mouseY() {
        return lastMouseY;
    }

    /** Called at the end of every game tick. */
    public void endTick() {
        java.util.Arrays.fill(mousePressedTick, false);
    }

    /** Characters typed since the last call (text fields); clears the buffer. */
    public String consumeTyped() {
        String text = typedChars.toString();
        typedChars.setLength(0);
        return text;
    }

    /** Backspace presses since the last call; resets the counter. */
    public int consumeBackspaces() {
        int count = backspaceCount;
        backspaceCount = 0;
        return count;
    }

    /** Mouse movement since last call: {dx, dy}. */
    public double[] consumeMouseDelta() {
        double[] delta = {mouseDeltaX, mouseDeltaY};
        mouseDeltaX = 0;
        mouseDeltaY = 0;
        return delta;
    }

    public int consumeScroll() {
        int whole = (int) scrollAccumulator;
        scrollAccumulator -= whole;
        return whole;
    }
}
