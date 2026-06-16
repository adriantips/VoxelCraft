package com.minecraft.gui;

import com.minecraft.render.FontTexture;
import com.minecraft.render.HudRenderer;

/** Title screen: play, options, quit. */
public class MainMenu extends GuiScreen {

    public static final String SINGLEPLAYER = "singleplayer";
    public static final String MULTIPLAYER = "multiplayer";
    public static final String SKIN = "skin";
    public static final String OPTIONS = "options";
    public static final String QUIT = "quit";

    public MainMenu() {
        add(SINGLEPLAYER, "Singleplayer");
        add(MULTIPLAYER, "Multiplayer");
        add(SKIN, "Skin...");
        add(OPTIONS, "Options...");
        add(QUIT, "Quit Game");
    }

    @Override
    protected String title() {
        return "Minecraft Classic";
    }

    @Override
    protected void layout(int width, int height) {
        int scale = HudRenderer.guiScale(width, height);
        int top = height / 2 - 44 * scale;
        place(find(SINGLEPLAYER), width, top, scale);
        place(find(MULTIPLAYER), width, top + 24 * scale, scale);
        place(find(SKIN), width, top + 48 * scale, scale);
        place(find(OPTIONS), width, top + 72 * scale, scale);
        place(find(QUIT), width, top + 96 * scale, scale);
    }

    @Override
    protected void renderContent(HudRenderer hud, int width, int height, int scale,
                                 double mx, double my) {
        String tagline = "a from-scratch voxel game";
        float tw = FontTexture.textWidth(tagline) * scale;
        hud.text(tagline, (width - tw) / 2f, height * 0.12f + 20 * scale, scale,
                0.85f, 0.85f, 0.85f, 1f);
    }
}
