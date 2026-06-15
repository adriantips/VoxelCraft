package com.minecraft.gui;

import com.minecraft.render.FontTexture;
import com.minecraft.render.HudRenderer;

import java.util.List;

/**
 * Lists existing save slots as a selectable column, with actions to play,
 * create, or delete. Selection is tracked by index; the play/delete buttons
 * disable until a world is picked. Up to {@link #MAX_VISIBLE} worlds show at
 * once (most-recently-played first).
 */
public class WorldSelectScreen extends GuiScreen {

    public static final String PLAY = "play";
    public static final String CREATE = "create";
    public static final String DELETE = "delete";
    public static final String CANCEL = "cancel";
    public static final String WORLD_PREFIX = "world:";
    private static final int MAX_VISIBLE = 5;

    private List<String> worlds = List.of();
    private int selectedIndex = -1;

    public WorldSelectScreen() {
        rebuild();
    }

    /** Refreshes the world list (call whenever the screen is opened). */
    public void setWorlds(List<String> worlds) {
        this.worlds = worlds;
        if (selectedIndex >= worlds.size()) {
            selectedIndex = -1;
        }
        rebuild();
    }

    public int selectedIndex() {
        return selectedIndex;
    }

    public String selectedWorld() {
        return selectedIndex >= 0 && selectedIndex < worlds.size()
                ? worlds.get(selectedIndex) : null;
    }

    public void select(int index) {
        selectedIndex = index;
        rebuild();
    }

    /** Parses a {@code world:N} action into its index, or -1. */
    public static int worldIndex(String action) {
        if (action != null && action.startsWith(WORLD_PREFIX)) {
            try {
                return Integer.parseInt(action.substring(WORLD_PREFIX.length()));
            } catch (NumberFormatException ignored) {
                return -1;
            }
        }
        return -1;
    }

    private void rebuild() {
        buttons.clear();
        int shown = Math.min(MAX_VISIBLE, worlds.size());
        for (int i = 0; i < shown; i++) {
            GuiButton button = add(WORLD_PREFIX + i, worlds.get(i));
            button.selected = i == selectedIndex;
        }
        add(PLAY, "Play Selected World").enabled = selectedIndex >= 0;
        add(CREATE, "Create New World");
        add(DELETE, "Delete").enabled = selectedIndex >= 0;
        add(CANCEL, "Cancel");
    }

    @Override
    protected String title() {
        return "Select World";
    }

    @Override
    protected void layout(int width, int height) {
        int scale = HudRenderer.guiScale(width, height);
        int shown = Math.min(MAX_VISIBLE, worlds.size());
        int top = (int) (height * 0.24);
        for (int i = 0; i < shown; i++) {
            place(find(WORLD_PREFIX + i), width, top + i * 22 * scale, scale);
        }
        int bottom = height - 96 * scale;
        place(find(PLAY), width, bottom, scale);
        place(find(DELETE), width, bottom + 24 * scale, scale);
        place(find(CREATE), width, bottom + 48 * scale, scale);
        place(find(CANCEL), width, bottom + 72 * scale, scale);
    }

    @Override
    protected void renderContent(HudRenderer hud, int width, int height, int scale,
                                 double mx, double my) {
        if (worlds.isEmpty()) {
            String msg = "No worlds yet - create one!";
            float tw = FontTexture.textWidth(msg) * scale;
            hud.text(msg, (width - tw) / 2f, height * 0.3f, scale, 0.85f, 0.85f, 0.85f, 1f);
        }
    }
}
