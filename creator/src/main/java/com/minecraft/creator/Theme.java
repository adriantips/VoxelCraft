package com.minecraft.creator;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;

/**
 * Hardcoded dark theme for the mod creator (a developer tool, not a consumer
 * UI). Colours match the spec's VS Code-like palette.
 */
public final class Theme {

    public static final Color BACKGROUND = Color.decode("#1e1e1e");
    public static final Color SURFACE = Color.decode("#252526");
    public static final Color BORDER = Color.decode("#3c3c3c");
    public static final Color TEXT = Color.decode("#d4d4d4");
    public static final Color ACCENT = Color.decode("#569cd6");

    public static final Color WARN = Color.decode("#e5b95a");
    public static final Color ERROR = Color.decode("#f14c4c");
    public static final Color RELOAD = Color.decode("#4ec9b0");
    public static final Color RUN_GREEN = Color.decode("#4ec94e");
    public static final Color RUN_RED = Color.decode("#f14c4c");

    private Theme() {
    }

    /** A monospace editor/console font, preferring JetBrains Mono if installed. */
    public static Font monospaced(int size) {
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames();
        String family = Arrays.asList(available).contains("JetBrains Mono")
                ? "JetBrains Mono" : Font.MONOSPACED;
        return new Font(family, Font.PLAIN, size);
    }

    /** Applies the dark palette to common Swing UIManager keys. */
    public static void applyGlobal() {
        javax.swing.UIManager.put("control", SURFACE);
        javax.swing.UIManager.put("text", TEXT);
        javax.swing.UIManager.put("nimbusBase", BACKGROUND);
        javax.swing.UIManager.put("nimbusFocus", ACCENT);
        javax.swing.UIManager.put("nimbusLightBackground", SURFACE);
        javax.swing.UIManager.put("info", SURFACE);
        javax.swing.UIManager.put("Tree.background", SURFACE);
        javax.swing.UIManager.put("Tree.textForeground", TEXT);
        javax.swing.UIManager.put("Panel.background", BACKGROUND);
    }
}
