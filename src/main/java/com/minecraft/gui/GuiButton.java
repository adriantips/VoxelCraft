package com.minecraft.gui;

import com.minecraft.render.FontTexture;
import com.minecraft.render.HudRenderer;

/**
 * A clickable menu button: a beveled gray rectangle with centered, shadowed
 * label text that lightens on hover and greys out when disabled. Geometry is in
 * window pixels so screens lay buttons out fresh whenever the window resizes.
 */
public class GuiButton {

    /** Identifies the button to its screen's click handler. */
    public final String action;
    public String label;
    public int x;
    public int y;
    public int width;
    public int height;
    public boolean enabled = true;
    /** Persistent visual selection (e.g. the chosen world in the list). */
    public boolean selected;

    public GuiButton(String action, String label) {
        this.action = action;
        this.label = label;
    }

    public boolean contains(double mx, double my) {
        return mx >= x && mx < x + width && my >= y && my < y + height;
    }

    public void render(HudRenderer hud, int scale, double mx, double my) {
        boolean hover = enabled && contains(mx, my);
        float base = enabled ? (hover ? 0.62f : 0.5f) : 0.36f;
        // Bevel: light top-left edge, dark bottom-right, mid face.
        hud.colorQuad(x, y, width, height, 0.05f, 0.05f, 0.05f, 1f);
        hud.colorQuad(x + scale, y + scale, width - 2 * scale, height - 2 * scale,
                base, base, base, 1f);
        hud.colorQuad(x + scale, y + scale, width - 2 * scale, scale,
                base + 0.12f, base + 0.12f, base + 0.12f, 1f);
        if (selected) {
            // Bright outline for the active selection.
            hud.colorQuad(x, y, width, scale, 1f, 1f, 0.6f, 1f);
            hud.colorQuad(x, y + height - scale, width, scale, 1f, 1f, 0.6f, 1f);
            hud.colorQuad(x, y, scale, height, 1f, 1f, 0.6f, 1f);
            hud.colorQuad(x + width - scale, y, scale, height, 1f, 1f, 0.6f, 1f);
        }

        float textW = FontTexture.textWidth(label) * scale;
        float tx = x + (width - textW) / 2f;
        float ty = y + (height - FontTexture.GLYPH_HEIGHT * scale) / 2f;
        float shade = enabled ? 1f : 0.6f;
        hud.text(label, tx, ty, scale, shade, shade, shade, 1f);
    }
}
