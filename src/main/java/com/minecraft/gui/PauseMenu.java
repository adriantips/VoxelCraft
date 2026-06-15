package com.minecraft.gui;

import com.minecraft.render.HudRenderer;

/** Shown when the game is paused with Esc; overlays the frozen world. */
public class PauseMenu extends GuiScreen {

    public static final String RESUME = "resume";
    public static final String OPTIONS = "options";
    public static final String QUIT_TO_TITLE = "quit_title";

    public PauseMenu() {
        add(RESUME, "Back to Game");
        add(OPTIONS, "Options...");
        add(QUIT_TO_TITLE, "Save and Quit to Title");
    }

    @Override
    protected String title() {
        return "Game Menu";
    }

    @Override
    protected boolean drawsDirtBackground() {
        return false;
    }

    @Override
    protected void layout(int width, int height) {
        int scale = HudRenderer.guiScale(width, height);
        int top = height / 2 - 30 * scale;
        place(find(RESUME), width, top, scale);
        place(find(OPTIONS), width, top + 24 * scale, scale);
        place(find(QUIT_TO_TITLE), width, top + 48 * scale, scale);
    }
}
