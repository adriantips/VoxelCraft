package com.minecraft.gui;

import com.minecraft.client.Options;
import com.minecraft.render.HudRenderer;

/**
 * Settings screen. Each button cycles or nudges one value and relabels itself
 * from the live {@link Options}, so the displayed state always matches what is
 * stored. The host screen applies the change and saves on Done.
 */
public class OptionsScreen extends GuiScreen {

    public static final String RENDER_DISTANCE = "renderDistance";
    public static final String FOV = "fov";
    public static final String VSYNC = "vsync";
    public static final String MASTER_DOWN = "masterDown";
    public static final String MASTER_UP = "masterUp";
    public static final String MUSIC_DOWN = "musicDown";
    public static final String MUSIC_UP = "musicUp";
    public static final String GAME_MODE = "gamemode";
    public static final String DONE = "done";

    private final Options options;
    /** In-world only: shows the game-mode toggle when a player exists. */
    private boolean showGameMode;
    private String gameModeLabel = "Survival";

    public OptionsScreen(Options options) {
        this.options = options;
        add(RENDER_DISTANCE, "");
        add(FOV, "");
        add(VSYNC, "");
        add(MASTER_DOWN, "-");
        add(MASTER_UP, "+");
        add(MUSIC_DOWN, "-");
        add(MUSIC_UP, "+");
        add(GAME_MODE, "");
        add(DONE, "Done");
    }

    /** Configures the game-mode row; hidden when not playing a world. */
    public void setGameMode(boolean show, String label) {
        this.showGameMode = show;
        this.gameModeLabel = label;
    }

    @Override
    protected String title() {
        return "Options";
    }

    @Override
    protected void layout(int width, int height) {
        int scale = HudRenderer.guiScale(width, height);
        int top = height / 2 - 52 * scale;
        find(RENDER_DISTANCE).label = "Render Distance: " + options.renderDistance + " chunks";
        find(FOV).label = "FOV: " + options.fov;
        find(VSYNC).label = "V-Sync: " + (options.vsync ? "ON" : "OFF");
        place(find(RENDER_DISTANCE), width, top, scale);
        place(find(FOV), width, top + 24 * scale, scale);
        place(find(VSYNC), width, top + 48 * scale, scale);

        // Volume rows: a label drawn in renderContent flanked by - / + buttons.
        layoutAdjuster(MASTER_DOWN, MASTER_UP, width, top + 72 * scale, scale);
        layoutAdjuster(MUSIC_DOWN, MUSIC_UP, width, top + 96 * scale, scale);

        GuiButton gameMode = find(GAME_MODE);
        gameMode.enabled = showGameMode;
        if (showGameMode) {
            gameMode.label = "Game Mode: " + gameModeLabel;
            place(gameMode, width, top + 120 * scale, scale);
            place(find(DONE), width, top + 148 * scale, scale);
        } else {
            gameMode.y = -1000; // park the hidden row off-screen
            place(find(DONE), width, top + 128 * scale, scale);
        }
    }

    private void layoutAdjuster(String down, String up, int width, int y, int scale) {
        int w = 20 * scale;
        int rowW = Math.min(200 * scale, width - 40 * scale);
        int left = (width - rowW) / 2;
        GuiButton d = find(down);
        d.x = left;
        d.y = y;
        d.width = w;
        d.height = 20 * scale;
        GuiButton u = find(up);
        u.x = left + rowW - w;
        u.y = y;
        u.width = w;
        u.height = 20 * scale;
    }

    @Override
    protected void renderContent(HudRenderer hud, int width, int height, int scale,
                                 double mx, double my) {
        int top = height / 2 - 52 * scale;
        drawVolumeLabel(hud, "Sound: " + percent(options.masterVolume), width, top + 72 * scale, scale);
        drawVolumeLabel(hud, "Music: " + percent(options.musicVolume), width, top + 96 * scale, scale);
    }

    private void drawVolumeLabel(HudRenderer hud, String text, int width, int y, int scale) {
        float tw = com.minecraft.render.FontTexture.textWidth(text) * scale;
        hud.text(text, (width - tw) / 2f, y + 6 * scale, scale, 1f, 1f, 1f, 1f);
    }

    private static String percent(float v) {
        return Math.round(v * 100) + "%";
    }
}
