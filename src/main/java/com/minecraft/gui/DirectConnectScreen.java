package com.minecraft.gui;

import com.minecraft.render.FontTexture;
import com.minecraft.render.HudRenderer;

/**
 * Direct-connect screen: one always-focused address field ({@code host} or
 * {@code host:port}) plus Connect and Cancel. Mirrors {@link CreateWorldScreen}'s
 * text-field handling — the host feeds typed characters in via {@link #typed}.
 */
public class DirectConnectScreen extends GuiScreen {

    public static final String FOCUS_ADDRESS = "focus_address";
    public static final String CONNECT = "connect_confirm";
    public static final String CANCEL = "cancel_connect";

    private final StringBuilder address = new StringBuilder("localhost:25565");

    public DirectConnectScreen() {
        add(FOCUS_ADDRESS, "");
        add(CONNECT, "Connect");
        add(CANCEL, "Cancel");
    }

    /** Resets to the default address for a fresh visit. */
    public void reset() {
        address.setLength(0);
        address.append("localhost:25565");
    }

    public String address() {
        return address.toString().trim();
    }

    @Override
    public void typed(String chars, int backspaces) {
        for (int i = 0; i < backspaces && address.length() > 0; i++) {
            address.deleteCharAt(address.length() - 1);
        }
        for (int i = 0; i < chars.length(); i++) {
            char c = chars.charAt(i);
            // Hostnames, IPv4 and a :port — letters, digits, dot, dash, colon.
            if ((Character.isLetterOrDigit(c) || c == '.' || c == '-' || c == ':')
                    && address.length() < 48) {
                address.append(c);
            }
        }
    }

    @Override
    protected String title() {
        return "Connect to Server";
    }

    @Override
    protected void layout(int width, int height) {
        int scale = HudRenderer.guiScale(width, height);
        int top = height / 2 - 10 * scale;
        place(find(FOCUS_ADDRESS), width, top, scale);
        place(find(CONNECT), width, height - 64 * scale, scale);
        place(find(CANCEL), width, height - 40 * scale, scale);
    }

    @Override
    protected void renderContent(HudRenderer hud, int width, int height, int scale,
                                 double mx, double my) {
        int top = height / 2 - 10 * scale;
        String caption = "Server Address";
        float cw = FontTexture.textWidth(caption) * scale;
        hud.text(caption, (width - cw) / 2f, top - 10 * scale, scale,
                0.85f, 0.85f, 0.85f, 1f);
        GuiButton box = find(FOCUS_ADDRESS);
        float ty = box.y + (box.height - FontTexture.GLYPH_HEIGHT * scale) / 2f;
        hud.text(address + "_", box.x + 6 * scale, ty, scale, 1f, 1f, 1f, 1f);
    }
}
