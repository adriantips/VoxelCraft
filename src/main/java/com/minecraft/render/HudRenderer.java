package com.minecraft.render;

import com.minecraft.block.Block;
import com.minecraft.item.Inventory;
import com.minecraft.item.Item;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.texture.TextureAtlas;
import com.minecraft.util.Direction;
import com.minecraft.util.Mat4;
import com.minecraft.world.BlockRegistry;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_DEPTH_TEST;
import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.GL_TRIANGLES;
import static org.lwjgl.opengl.GL11.glBindTexture;
import static org.lwjgl.opengl.GL11.glBlendFunc;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glDrawArrays;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL15.GL_ARRAY_BUFFER;
import static org.lwjgl.opengl.GL15.GL_DYNAMIC_DRAW;
import static org.lwjgl.opengl.GL15.glBindBuffer;
import static org.lwjgl.opengl.GL15.glBufferData;
import static org.lwjgl.opengl.GL15.glDeleteBuffers;
import static org.lwjgl.opengl.GL15.glGenBuffers;
import static org.lwjgl.opengl.GL20.glEnableVertexAttribArray;
import static org.lwjgl.opengl.GL20.glVertexAttribPointer;
import static org.lwjgl.opengl.GL30.glBindVertexArray;
import static org.lwjgl.opengl.GL30.glDeleteVertexArrays;
import static org.lwjgl.opengl.GL30.glGenVertexArrays;

/**
 * Screen-space drawing: crosshair, hotbar, text and item icons. Also serves
 * as the primitive library for GUI screens (quads, isometric block icons,
 * shadowed text). Use between {@link #begin} and {@link #end}.
 */
public class HudRenderer {

    private static final String VERTEX_SOURCE = """
            #version 330 core
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec2 aUv;
            uniform mat4 uProj;
            out vec2 vUv;
            void main() {
                gl_Position = uProj * vec4(aPos, 0.0, 1.0);
                vUv = aUv;
            }
            """;

    private static final String FRAGMENT_SOURCE = """
            #version 330 core
            in vec2 vUv;
            uniform sampler2D uTex;
            uniform int uTextured;
            uniform vec4 uColor;
            out vec4 oColor;
            void main() {
                if (uTextured == 1) {
                    vec4 t = texture(uTex, vUv);
                    if (t.a < 0.05) discard;
                    oColor = t * uColor;
                } else {
                    oColor = uColor;
                }
            }
            """;

    /** Shades matching BlockRenderer's UP / NORTH / EAST face shades. */
    private static final float ICON_SHADE_TOP = 1.0f;
    private static final float ICON_SHADE_LEFT = 0.8f;
    private static final float ICON_SHADE_RIGHT = 0.6f;

    private Shader shader;
    private int vao;
    private int vbo;

    private TextureAtlas atlas;
    private FontTexture font;
    /** 0 = none, 1 = atlas, 2 = font. Avoids redundant binds per draw. */
    private int boundTexture;

    public void init() {
        shader = new Shader(VERTEX_SOURCE, FRAGMENT_SOURCE);
        vao = glGenVertexArrays();
        vbo = glGenBuffers();
        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        int stride = 4 * Float.BYTES;
        glVertexAttribPointer(0, 2, GL_FLOAT, false, stride, 0);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(1, 2, GL_FLOAT, false, stride, 2 * Float.BYTES);
        glEnableVertexAttribArray(1);
        glBindVertexArray(0);
    }

    /** GUI pixel scale for a window size (Minecraft-style integer scaling). */
    public static int guiScale(int width, int height) {
        return Math.max(1, Math.min(width / 320, height / 240));
    }

    /** Sets up 2D state. All drawing calls must happen before {@link #end}. */
    public void begin(int width, int height, TextureAtlas atlas, FontTexture font) {
        this.atlas = atlas;
        this.font = font;
        this.boundTexture = 0;
        glDisable(GL_DEPTH_TEST);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        shader.use();
        shader.setMat4("uProj", Mat4.orthographic(0, width, height, 0, -1, 1));
        shader.setInt("uTex", 0);
    }

    public void end() {
        glDisable(GL_BLEND);
        glEnable(GL_DEPTH_TEST);
        boundTexture = 0;
    }

    public void drawCrosshair(int width, int height) {
        int scale = guiScale(width, height);
        float cx = width / 2f;
        float cy = height / 2f;
        colorQuad(cx - 4.5f * scale, cy - 0.5f * scale, 9 * scale, scale, 1, 1, 1, 0.8f);
        colorQuad(cx - 0.5f * scale, cy - 4.5f * scale, scale, 9 * scale, 1, 1, 1, 0.8f);
    }

    public void drawHotbar(int width, int height, Inventory inventory, int selectedSlot) {
        int scale = guiScale(width, height);
        int slot = 20 * scale;
        int barWidth = slot * Inventory.HOTBAR_SIZE;
        int x0 = (width - barWidth) / 2;
        int y0 = height - slot - 2 * scale;
        for (int i = 0; i < Inventory.HOTBAR_SIZE; i++) {
            int sx = x0 + i * slot;
            colorQuad(sx, y0, slot - scale, slot - scale, 0, 0, 0, 0.45f);
            itemStack(inventory.get(i), sx, y0, slot - scale, scale);
        }
        // Selection border.
        int sx = x0 + selectedSlot * slot;
        int t = scale;
        colorQuad(sx - t, y0 - t, slot + t, t, 1, 1, 1, 0.9f);
        colorQuad(sx - t, y0 + slot - scale, slot + t, t, 1, 1, 1, 0.9f);
        colorQuad(sx - t, y0 - t, t, slot + t, 1, 1, 1, 0.9f);
        colorQuad(sx + slot - scale, y0 - t, t, slot + t, 1, 1, 1, 0.9f);
    }

    /** Row of ten hearts above the hotbar; 1 health = half a heart. */
    public void drawHealth(int width, int height, int health) {
        int scale = guiScale(width, height);
        int slot = 20 * scale;
        int barWidth = slot * Inventory.HOTBAR_SIZE;
        int x0 = (width - barWidth) / 2;
        int y = height - slot - 2 * scale - 16 * scale;
        for (int i = 0; i < 10; i++) {
            float hx = x0 + i * 8 * scale;
            texQuad(hx, y, 9 * scale, 9 * scale,
                    TextureAtlas.uvSub(TextureAtlas.TILE_HEART_BG, 0, 0, 9, 9));
            int hp = health - i * 2;
            if (hp >= 2) {
                texQuad(hx, y, 9 * scale, 9 * scale,
                        TextureAtlas.uvSub(TextureAtlas.TILE_HEART_FULL, 0, 0, 9, 9));
            } else if (hp == 1) {
                texQuad(hx, y, 9 * scale, 9 * scale,
                        TextureAtlas.uvSub(TextureAtlas.TILE_HEART_HALF, 0, 0, 9, 9));
            }
        }
    }

    /** Row of ten drumsticks above the hotbar, right-aligned; 1 hunger = half. */
    public void drawFood(int width, int height, int hunger) {
        int scale = guiScale(width, height);
        int slot = 20 * scale;
        int barWidth = slot * Inventory.HOTBAR_SIZE;
        int right = (width - barWidth) / 2 + barWidth;
        int y = height - slot - 2 * scale - 16 * scale;
        for (int i = 0; i < 10; i++) {
            float hx = right - 9 * scale - i * 8 * scale;
            texQuad(hx, y, 9 * scale, 9 * scale,
                    TextureAtlas.uvSub(TextureAtlas.TILE_FOOD_BG, 0, 0, 9, 9));
            int hp = hunger - i * 2;
            if (hp >= 2) {
                texQuad(hx, y, 9 * scale, 9 * scale,
                        TextureAtlas.uvSub(TextureAtlas.TILE_FOOD_FULL, 0, 0, 9, 9));
            } else if (hp == 1) {
                texQuad(hx, y, 9 * scale, 9 * scale,
                        TextureAtlas.uvSub(TextureAtlas.TILE_FOOD_HALF, 0, 0, 9, 9));
            }
        }
    }

    /**
     * Row of up to ten armor icons above the hearts; one armor point fills half
     * an icon (so 20 points = ten full icons). Drawn procedurally as little
     * steel chestplates over dark sockets.
     */
    public void drawArmor(int width, int height, int points) {
        if (points <= 0) {
            return;
        }
        int scale = guiScale(width, height);
        int slot = 20 * scale;
        int barWidth = slot * Inventory.HOTBAR_SIZE;
        int x0 = (width - barWidth) / 2;
        int y = height - slot - 2 * scale - 25 * scale; // one row above the hearts
        for (int i = 0; i < 10; i++) {
            float ix = x0 + i * 8 * scale;
            colorQuad(ix, y, 9 * scale, 9 * scale, 0.10f, 0.10f, 0.12f, 0.85f); // empty socket
            int p = points - i * 2;
            if (p >= 2) {
                armorPlate(ix, y, scale, ix + 9 * scale);       // full
            } else if (p == 1) {
                armorPlate(ix, y, scale, ix + 5 * scale);       // half (left)
            }
        }
    }

    /** Steel chestplate glyph, clipped to {@code maxX} for the half state. */
    private void armorPlate(float x, float y, int s, float maxX) {
        clampQuad(x + s, y + s, 7 * s, 2 * s, maxX);            // shoulder bar
        clampQuad(x + s, y + 3 * s, 2 * s, 2 * s, maxX);        // left strap
        clampQuad(x + 6 * s, y + 3 * s, 2 * s, 2 * s, maxX);    // right strap
        clampQuad(x + 2 * s, y + 4 * s, 5 * s, 4 * s, maxX);    // torso
    }

    private void clampQuad(float x, float y, float w, float h, float maxX) {
        float ww = Math.min(w, maxX - x);
        if (ww > 0) {
            colorQuad(x, y, ww, h, 0.82f, 0.84f, 0.90f, 1f);
        }
    }

    /**
     * Experience bar just above the hotbar: a green fill over a dark track with
     * the level number centred above. Only meaningful when the player has XP.
     */
    public void drawXp(int width, int height, int level, float progress) {
        int scale = guiScale(width, height);
        int slot = 20 * scale;
        int barWidth = slot * Inventory.HOTBAR_SIZE;
        int x0 = (width - barWidth) / 2;
        int y = height - slot - 2 * scale - 6 * scale;
        colorQuad(x0, y, barWidth, 3 * scale, 0.1f, 0.1f, 0.1f, 0.8f);
        colorQuad(x0, y, barWidth * Math.max(0f, Math.min(1f, progress)), 3 * scale,
                0.45f, 0.92f, 0.2f, 1f);
        if (level > 0) {
            String s = Integer.toString(level);
            float tx = (width - FontTexture.textWidth(s) * scale) / 2f;
            text(s, tx, y - 3 * scale, scale, 0.5f, 1f, 0.3f, 1f);
        }
    }

    /** Icon plus count, centered in a cell at (x, y) of the given size. */
    public void itemStack(ItemStack stack, float x, float y, float cell, int scale) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        if (stack.isBlock()) {
            blockIcon(stack.id(), x + cell / 2, y + cell / 2, 13 * scale);
        } else {
            itemIcon(stack.id(), x + cell / 2, y + cell / 2, 14 * scale);
        }
        if (stack.count() > 1) {
            String count = Integer.toString(stack.count());
            float tx = x + cell - FontTexture.textWidth(count) * scale - scale;
            float ty = y + cell - FontTexture.GLYPH_HEIGHT * scale;
            text(count, tx, ty, scale, 1, 1, 1, 1);
        }
        // Durability bar for worn tools.
        Item item = ItemRegistry.get(stack.id());
        if (item != null && item.isTool() && stack.damage() > 0) {
            float frac = 1f - (float) stack.damage() / item.tier.durability;
            float barW = (cell - 4 * scale) * Math.max(0f, frac);
            colorQuad(x + 2 * scale, y + cell - 3 * scale, cell - 4 * scale, scale, 0, 0, 0, 0.8f);
            colorQuad(x + 2 * scale, y + cell - 3 * scale, barW, scale,
                    1f - frac, frac, 0.1f, 1f);
        }
    }

    /** Flat sprite icon for a non-block item, centered at (cx, cy). */
    public void itemIcon(int itemId, float cx, float cy, float size) {
        Item item = ItemRegistry.get(itemId);
        if (item == null) {
            return;
        }
        texQuad(cx - size / 2, cy - size / 2, size, size, TextureAtlas.uv(item.tile));
    }

    /**
     * Isometric block icon centered at (cx, cy); size is the silhouette
     * width and height in pixels.
     */
    public void blockIcon(int blockId, float cx, float cy, float size) {
        Block block = BlockRegistry.get(blockId);
        float w = size / 2f;
        float t = cx, tY = cy - w;          // top vertex
        float r = cx + w, rY = cy - w / 2;  // right vertex
        float l = cx - w, lY = cy - w / 2;  // left vertex
        float m = cx, mY = cy;              // middle vertex
        float bl = cx - w, blY = cy + w / 2;
        float br = cx + w, brY = cy + w / 2;
        float b = cx, bY = cy + w;

        // Top diamond: visual corners back, right, front, left.
        texQuad4(new float[]{t, tY, r, rY, m, mY, l, lY},
                TextureAtlas.uv(block.tile(Direction.UP)), ICON_SHADE_TOP);
        // Left face.
        texQuad4(new float[]{l, lY, m, mY, b, bY, bl, blY},
                TextureAtlas.uv(block.tile(Direction.NORTH)), ICON_SHADE_LEFT);
        // Right face.
        texQuad4(new float[]{m, mY, r, rY, br, brY, b, bY},
                TextureAtlas.uv(block.tile(Direction.EAST)), ICON_SHADE_RIGHT);
    }

    /** Text with a dark drop shadow, Minecraft style. */
    public void text(String s, float x, float y, int scale, float r, float g, float b, float a) {
        rawText(s, x + scale, y + scale, scale, r * 0.25f, g * 0.25f, b * 0.25f, a);
        rawText(s, x, y, scale, r, g, b, a);
    }

    private void rawText(String s, float x, float y, int scale, float r, float g, float b, float a) {
        bindFont();
        shader.setInt("uTextured", 1);
        shader.setVec4("uColor", r, g, b, a);
        float cell = 8 * scale;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != ' ') {
                float[] uv = FontTexture.uv(c);
                drawQuad(x, y, cell, cell, uv[0], uv[1], uv[2], uv[3]);
            }
            x += FontTexture.GLYPH_WIDTH * scale;
        }
    }

    public void colorQuad(float x, float y, float w, float h, float r, float g, float b, float a) {
        shader.setInt("uTextured", 0);
        shader.setVec4("uColor", r, g, b, a);
        drawQuad(x, y, w, h, 0, 0, 0, 0);
    }

    /**
     * Draws a quad textured by an arbitrary GL texture filling its whole UV
     * range (used by the skin editor to blit the live skin onto the canvas).
     * The next atlas/font draw rebinds, so this is safe to interleave.
     */
    public void texQuadExternal(int tex, float x, float y, float w, float h) {
        glBindTexture(GL_TEXTURE_2D, tex);
        boundTexture = -1; // force the next atlas/font draw to rebind
        shader.setInt("uTextured", 1);
        shader.setVec4("uColor", 1, 1, 1, 1);
        drawQuad(x, y, w, h, 0, 0, 1, 1);
    }

    /** Axis-aligned quad textured with an atlas tile UV rect {u0,v0,u1,v1}. */
    public void texQuad(float x, float y, float w, float h, float[] uv) {
        bindAtlas();
        shader.setInt("uTextured", 1);
        shader.setVec4("uColor", 1, 1, 1, 1);
        drawQuad(x, y, w, h, uv[0], uv[1], uv[2], uv[3]);
    }

    /**
     * Arbitrary quad from four corners {x0,y0, x1,y1, x2,y2, x3,y3} mapped to
     * the UV rect corners (u0,v0)(u1,v0)(u1,v1)(u0,v1), tinted by shade.
     */
    public void texQuad4(float[] xy, float[] uv, float shade) {
        bindAtlas();
        shader.setInt("uTextured", 1);
        shader.setVec4("uColor", shade, shade, shade, 1);
        float[] us = {uv[0], uv[2], uv[2], uv[0]};
        float[] vs = {uv[1], uv[1], uv[3], uv[3]};
        int[] order = {0, 1, 2, 0, 2, 3};
        float[] verts = new float[24];
        int v = 0;
        for (int i : order) {
            verts[v++] = xy[i * 2];
            verts[v++] = xy[i * 2 + 1];
            verts[v++] = us[i];
            verts[v++] = vs[i];
        }
        submit(verts);
    }

    private void bindAtlas() {
        if (boundTexture != 1) {
            atlas.bind();
            boundTexture = 1;
        }
    }

    private void bindFont() {
        if (boundTexture != 2) {
            font.bind();
            boundTexture = 2;
        }
    }

    private void drawQuad(float x, float y, float w, float h, float u0, float v0, float u1, float v1) {
        float[] verts = {
                x, y, u0, v0,
                x + w, y, u1, v0,
                x + w, y + h, u1, v1,
                x, y, u0, v0,
                x + w, y + h, u1, v1,
                x, y + h, u0, v1,
        };
        submit(verts);
    }

    private void submit(float[] verts) {
        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        FloatBuffer buffer = MemoryUtil.memAllocFloat(verts.length);
        buffer.put(verts).flip();
        glBufferData(GL_ARRAY_BUFFER, buffer, GL_DYNAMIC_DRAW);
        MemoryUtil.memFree(buffer);
        glDrawArrays(GL_TRIANGLES, 0, verts.length / 4);
    }

    public void dispose() {
        shader.dispose();
        glDeleteVertexArrays(vao);
        glDeleteBuffers(vbo);
    }
}
