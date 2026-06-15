package com.minecraft.gui;

import com.minecraft.entity.GameMode;
import com.minecraft.render.FontTexture;
import com.minecraft.render.HudRenderer;

/**
 * New-world setup: a name field and an optional seed field, plus Create and
 * Cancel. The two fields are buttons that grab keyboard focus when clicked; the
 * host feeds typed characters in through {@link #typed}. An empty seed means a
 * random world.
 */
public class CreateWorldScreen extends GuiScreen {

    public static final String FOCUS_NAME = "focus_name";
    public static final String FOCUS_SEED = "focus_seed";
    public static final String GAME_MODE = "toggle_gamemode";
    public static final String CREATE = "create_confirm";
    public static final String CANCEL = "cancel_create";

    private final StringBuilder name = new StringBuilder("World");
    private final StringBuilder seed = new StringBuilder();
    /** 0 = name field focused, 1 = seed field focused. */
    private int focus;
    private GameMode gameMode = GameMode.SURVIVAL;

    public CreateWorldScreen() {
        add(FOCUS_NAME, "");
        add(FOCUS_SEED, "");
        add(GAME_MODE, "");
        add(CREATE, "Create New World");
        add(CANCEL, "Cancel");
    }

    /** Resets the fields for a fresh visit with a suggested unique name. */
    public void reset(String suggestedName) {
        name.setLength(0);
        name.append(suggestedName);
        seed.setLength(0);
        focus = 0;
        gameMode = GameMode.SURVIVAL;
    }

    public GameMode gameMode() {
        return gameMode;
    }

    public void toggleGameMode() {
        gameMode = gameMode.other();
    }

    public String worldName() {
        return name.toString();
    }

    public String seedText() {
        return seed.toString();
    }

    public void setFocus(String action) {
        focus = FOCUS_SEED.equals(action) ? 1 : 0;
    }

    @Override
    public void typed(String chars, int backspaces) {
        StringBuilder field = focus == 0 ? name : seed;
        for (int i = 0; i < backspaces && field.length() > 0; i++) {
            field.deleteCharAt(field.length() - 1);
        }
        for (int i = 0; i < chars.length(); i++) {
            char c = chars.charAt(i);
            if (c >= 32 && c < 127 && field.length() < 32) {
                field.append(c);
            }
        }
    }

    @Override
    protected String title() {
        return "Create New World";
    }

    @Override
    protected void layout(int width, int height) {
        int scale = HudRenderer.guiScale(width, height);
        int top = height / 2 - 30 * scale;
        // Field "buttons" are just clickable boxes; labels drawn in content.
        place(find(FOCUS_NAME), width, top, scale);
        place(find(FOCUS_SEED), width, top + 44 * scale, scale);
        find(GAME_MODE).label = "Game Mode: "
                + (gameMode == GameMode.CREATIVE ? "Creative" : "Survival");
        place(find(GAME_MODE), width, top + 88 * scale, scale);
        // Stack the action buttons under the game-mode toggle so they never
        // collide with it on short windows (was anchored to the bottom edge).
        place(find(CREATE), width, top + 122 * scale, scale);
        place(find(CANCEL), width, top + 146 * scale, scale);
    }

    @Override
    protected void renderContent(HudRenderer hud, int width, int height, int scale,
                                 double mx, double my) {
        int top = height / 2 - 30 * scale;
        caption(hud, "World Name", width, top - 10 * scale, scale);
        caption(hud, "Seed (blank = random)", width, top + 34 * scale, scale);
        // Field contents with a caret on the focused one.
        GuiButton nameBox = find(FOCUS_NAME);
        GuiButton seedBox = find(FOCUS_SEED);
        fieldText(hud, name.toString() + (focus == 0 ? "_" : ""), nameBox, scale);
        fieldText(hud, seed.toString() + (focus == 1 ? "_" : ""), seedBox, scale);
    }

    private void caption(HudRenderer hud, String text, int width, int y, int scale) {
        float tw = FontTexture.textWidth(text) * scale;
        hud.text(text, (width - tw) / 2f, y, scale, 0.85f, 0.85f, 0.85f, 1f);
    }

    private void fieldText(HudRenderer hud, String text, GuiButton box, int scale) {
        float ty = box.y + (box.height - FontTexture.GLYPH_HEIGHT * scale) / 2f;
        hud.text(text, box.x + 6 * scale, ty, scale, 1f, 1f, 1f, 1f);
    }
}
