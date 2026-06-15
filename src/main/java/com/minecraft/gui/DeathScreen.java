package com.minecraft.gui;

import com.minecraft.render.HudRenderer;

/** Game-over screen with a respawn or return-to-title choice. */
public class DeathScreen extends GuiScreen {

    public static final String RESPAWN = "respawn";
    public static final String TITLE = "title";

    public DeathScreen() {
        add(RESPAWN, "Respawn");
        add(TITLE, "Title Menu");
    }

    @Override
    protected String title() {
        return "You died!";
    }

    @Override
    protected boolean drawsDirtBackground() {
        return false;
    }

    @Override
    protected void renderContent(HudRenderer hud, int width, int height, int scale,
                                 double mx, double my) {
        // A blood-red wash over the dimmed world.
        hud.colorQuad(0, 0, width, height, 0.45f, 0.0f, 0.0f, 0.35f);
    }

    @Override
    protected void layout(int width, int height) {
        int scale = HudRenderer.guiScale(width, height);
        int top = height / 2;
        place(find(RESPAWN), width, top, scale);
        place(find(TITLE), width, top + 24 * scale, scale);
    }
}
