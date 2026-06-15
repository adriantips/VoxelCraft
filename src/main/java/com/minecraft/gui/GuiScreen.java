package com.minecraft.gui;

import com.minecraft.render.FontTexture;
import com.minecraft.render.HudRenderer;
import com.minecraft.texture.TextureAtlas;
import com.minecraft.util.Direction;
import com.minecraft.world.BlockRegistry;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for every full-screen menu (title, world select, options, pause,
 * death). Subclasses lay out {@link GuiButton}s in window pixels and may draw
 * extra content; the base handles the dirt background, the centered title, the
 * button row and hit-testing clicks back to a button action string.
 */
public abstract class GuiScreen {

    protected final List<GuiButton> buttons = new ArrayList<>();

    /** Heading drawn near the top of the screen. */
    protected abstract String title();

    /** Positions buttons for the current window size. Called every frame. */
    protected abstract void layout(int width, int height);

    /** Whether to paint the tiled dirt backdrop (menus) or leave the world. */
    protected boolean drawsDirtBackground() {
        return true;
    }

    /** Optional extra drawing (value labels, world list captions, ...). */
    protected void renderContent(HudRenderer hud, int width, int height, int scale,
                                 double mx, double my) {
    }

    /** Handles a typed key while focused (text fields). Returns an action or null. */
    public String key(int glfwKey) {
        return null;
    }

    /** Feeds typed text to a focused field; default screens ignore it. */
    public void typed(String chars, int backspaces) {
    }

    public final void render(HudRenderer hud, int width, int height, double mx, double my) {
        int scale = HudRenderer.guiScale(width, height);
        layout(width, height);
        if (drawsDirtBackground()) {
            drawDirt(hud, width, height, scale);
        } else {
            hud.colorQuad(0, 0, width, height, 0, 0, 0, 0.6f);
        }
        String title = title();
        int titleScale = scale * 2;
        float tw = FontTexture.textWidth(title) * titleScale;
        hud.text(title, (width - tw) / 2f, height * 0.12f, titleScale, 1f, 1f, 1f, 1f);

        renderContent(hud, width, height, scale, mx, my);
        for (GuiButton button : buttons) {
            button.render(hud, scale, mx, my);
        }
    }

    /** Returns the action of the enabled button under the cursor, or null. */
    public final String click(double mx, double my) {
        for (GuiButton button : buttons) {
            if (button.enabled && button.contains(mx, my)) {
                return button.action;
            }
        }
        return null;
    }

    // ---- layout helpers -------------------------------------------------

    protected GuiButton add(String action, String label) {
        GuiButton button = new GuiButton(action, label);
        buttons.add(button);
        return button;
    }

    protected GuiButton find(String action) {
        for (GuiButton button : buttons) {
            if (button.action.equals(action)) {
                return button;
            }
        }
        return null;
    }

    /** Places a button as a centered row of the standard menu width. */
    protected void place(GuiButton button, int width, int y, int scale) {
        int w = Math.min(200 * scale, width - 40 * scale);
        button.width = w;
        button.height = 20 * scale;
        button.x = (width - w) / 2;
        button.y = y;
    }

    private void drawDirt(HudRenderer hud, int width, int height, int scale) {
        int tile = BlockRegistry.get(BlockRegistry.DIRT).tile(Direction.UP);
        float[] uv = TextureAtlas.uv(tile);
        int cell = 32 * scale;
        for (int y = 0; y < height; y += cell) {
            for (int x = 0; x < width; x += cell) {
                hud.texQuad(x, y, cell, cell, uv);
            }
        }
        // Darken so the bright dirt reads as a menu backdrop.
        hud.colorQuad(0, 0, width, height, 0, 0, 0, 0.55f);
    }
}
