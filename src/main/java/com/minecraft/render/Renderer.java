package com.minecraft.render;

import com.minecraft.block.Block;
import com.minecraft.client.AnvilScreen;
import com.minecraft.client.Camera;
import com.minecraft.client.EnchantScreen;
import com.minecraft.client.FurnaceScreen;
import com.minecraft.client.InventoryScreen;
import com.minecraft.entity.Player;
import com.minecraft.entity.Xp;
import com.minecraft.entity.XpOrb;
import com.minecraft.item.Item;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.texture.TextureAtlas;
import com.minecraft.util.Direction;
import com.minecraft.util.Frustum;
import com.minecraft.util.Mat4;
import com.minecraft.util.MathUtil;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.LightningBolt;
import com.minecraft.world.World;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_CCW;
import static org.lwjgl.opengl.GL11.GL_CULL_FACE;
import static org.lwjgl.opengl.GL11.GL_CW;
import static org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_DEPTH_TEST;
import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_LEQUAL;
import static org.lwjgl.opengl.GL11.GL_LINES;
import static org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_SCISSOR_TEST;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_TRIANGLES;
import static org.lwjgl.opengl.GL11.glBlendFunc;
import static org.lwjgl.opengl.GL11.glClear;
import static org.lwjgl.opengl.GL11.glClearColor;
import static org.lwjgl.opengl.GL11.glDepthFunc;
import static org.lwjgl.opengl.GL11.glDepthMask;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glDrawArrays;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glFrontFace;
import static org.lwjgl.opengl.GL11.glScissor;
import static org.lwjgl.opengl.GL11.glViewport;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13.glActiveTexture;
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

/** Master renderer: sky clear, chunk passes, block highlight, HUD. */
public class Renderer {

    private static final String CHUNK_VERTEX_SOURCE = """
            #version 330 core
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec2 aUv;
            layout(location = 2) in float aShade;
            layout(location = 3) in float aSky;
            layout(location = 4) in float aBlock;
            uniform mat4 uProj;
            uniform mat4 uView;
            out vec2 vUv;
            out float vShade;
            out float vSky;
            out float vBlock;
            out float vDist;
            void main() {
                vec4 viewPos = uView * vec4(aPos, 1.0);
                gl_Position = uProj * viewPos;
                vUv = aUv;
                vShade = aShade;
                vSky = aSky;
                vBlock = aBlock;
                vDist = length(viewPos.xyz);
            }
            """;

    private static final String CHUNK_FRAGMENT_SOURCE = """
            #version 330 core
            in vec2 vUv;
            in float vShade;
            in float vSky;
            in float vBlock;
            in float vDist;
            uniform sampler2D uTex;
            uniform vec3 uFogColor;
            uniform float uFogStart;
            uniform float uFogEnd;
            uniform float uDayFactor;
            uniform float uMinLight;
            uniform vec4 uTint;
            out vec4 oColor;
            void main() {
                vec4 t = texture(uTex, vUv);
                if (t.a < 0.1) discard;
                // Sky light dims with the day; block light is constant. The
                // per-dimension floor keeps unlit areas dark but not pitch black.
                float light = max(vSky * uDayFactor, vBlock);
                light = uMinLight + (1.0 - uMinLight) * light;
                vec3 c = t.rgb * vShade * light * uTint.rgb;
                c = mix(c, vec3(1.0), uTint.a);
                float fog = clamp((vDist - uFogStart) / (uFogEnd - uFogStart), 0.0, 1.0);
                oColor = vec4(mix(c, uFogColor, fog), t.a);
            }
            """;

    private static final String LINE_VERTEX_SOURCE = """
            #version 330 core
            layout(location = 0) in vec3 aPos;
            uniform mat4 uProj;
            uniform mat4 uView;
            void main() {
                gl_Position = uProj * uView * vec4(aPos, 1.0);
            }
            """;

    private static final String LINE_FRAGMENT_SOURCE = """
            #version 330 core
            uniform vec4 uColor;
            out vec4 oColor;
            void main() {
                oColor = uColor;
            }
            """;

    private static final float SKY_R = 0.63f;
    private static final float SKY_G = 0.78f;
    private static final float SKY_B = 1.0f;
    private static final float NIGHT_R = 0.015f;
    private static final float NIGHT_G = 0.02f;
    private static final float NIGHT_B = 0.06f;
    /** Light level at midnight; noon is 1. */
    private static final float MIN_AMBIENT = 0.22f;

    private final TextureAtlas atlas = new TextureAtlas();
    private final FontTexture font = new FontTexture();
    private final ChunkRenderer chunkRenderer = new ChunkRenderer();
    private final HudRenderer hud = new HudRenderer();
    private final EntityRenderer entityRenderer = new EntityRenderer();
    private final Frustum frustum = new Frustum();

    private int fovDegrees = 70;
    /** Free-running phase for the nausea view wobble. */
    private float nauseaPhase;

    // Rain: per-streak camera-relative offsets and a falling Y, wrapped in a
    // band around the camera. Seeded once, then advanced each frame.
    private static final int RAIN_STREAKS = 500;
    private static final float RAIN_RADIUS = 16f;
    private static final float RAIN_FALL = 0.6f;
    private final float[] rainDx = new float[RAIN_STREAKS];
    private final float[] rainDz = new float[RAIN_STREAKS];
    private final float[] rainY = new float[RAIN_STREAKS];
    private boolean rainSeeded;

    private Shader chunkShader;
    private Shader lineShader;
    private int lineVao;
    private int lineVbo;
    private int crackVao;
    private int crackVbo;

    public void init() {
        glEnable(GL_DEPTH_TEST);
        glDepthFunc(GL_LEQUAL);
        // Faces are emitted for both winding orders; revisit when auditing winding.
        glDisable(GL_CULL_FACE);

        atlas.init();
        font.init();
        hud.init();
        entityRenderer.init();
        chunkShader = new Shader(CHUNK_VERTEX_SOURCE, CHUNK_FRAGMENT_SOURCE);
        lineShader = new Shader(LINE_VERTEX_SOURCE, LINE_FRAGMENT_SOURCE);

        lineVao = glGenVertexArrays();
        lineVbo = glGenBuffers();
        glBindVertexArray(lineVao);
        glBindBuffer(GL_ARRAY_BUFFER, lineVbo);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 3 * Float.BYTES, 0);
        glEnableVertexAttribArray(0);
        glBindVertexArray(0);

        // Crack overlay cube in the chunk shader's vertex format.
        crackVao = glGenVertexArrays();
        crackVbo = glGenBuffers();
        glBindVertexArray(crackVao);
        glBindBuffer(GL_ARRAY_BUFFER, crackVbo);
        int stride = 8 * Float.BYTES;
        glVertexAttribPointer(0, 3, GL_FLOAT, false, stride, 0);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(1, 2, GL_FLOAT, false, stride, 3 * Float.BYTES);
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(2, 1, GL_FLOAT, false, stride, 5 * Float.BYTES);
        glEnableVertexAttribArray(2);
        glVertexAttribPointer(3, 1, GL_FLOAT, false, stride, 6 * Float.BYTES);
        glEnableVertexAttribArray(3);
        glVertexAttribPointer(4, 1, GL_FLOAT, false, stride, 7 * Float.BYTES);
        glEnableVertexAttribArray(4);
        glBindVertexArray(0);
    }

    public ChunkRenderer chunkRenderer() {
        return chunkRenderer;
    }

    /** Field of view in degrees, from the options screen. */
    public void setFov(int degrees) {
        this.fovDegrees = degrees;
    }

    /** Renders a full-screen menu over a cleared background (no world). */
    public void renderGui(com.minecraft.gui.GuiScreen screen, int width, int height,
                          double mouseX, double mouseY) {
        glViewport(0, 0, width, height);
        glClearColor(0, 0, 0, 1f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        hud.begin(width, height, atlas, font);
        screen.render(hud, width, height, mouseX, mouseY);
        hud.end();
    }

    /** Overlays a menu on top of the already-rendered world (pause, death). */
    public void renderOverlay(com.minecraft.gui.GuiScreen screen, int width, int height,
                              double mouseX, double mouseY) {
        hud.begin(width, height, atlas, font);
        screen.render(hud, width, height, mouseX, mouseY);
        hud.end();
    }

    /**
     * Skin editor: a live 3D model preview in the left panel viewport, then the
     * 2D canvas, tools and color picker on top. The editor owns its own layout
     * and hit-testing; this only wires the GL model preview and the HUD pass.
     */
    public void renderSkinEditor(com.minecraft.gui.SkinEditorScreen editor,
                                 int width, int height, double mouseX, double mouseY) {
        glViewport(0, 0, width, height);
        glClearColor(0.16f, 0.16f, 0.19f, 1f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        int[] vp = editor.previewViewport(width, height);
        int skinTex = entityRenderer.resolveSkin("local", editor.pixels(), editor.version());
        renderSkinModel(vp[0], vp[1], vp[2], vp[3], width, height, skinTex, editor.slim(),
                editor.previewYaw(), editor.previewPitch(), editor.zoom());

        hud.begin(width, height, atlas, font);
        editor.render(hud, width, height, mouseX, mouseY, skinTex);
        hud.end();
    }

    /** Renders the editor's player model into a sub-viewport (top-left coords). */
    private void renderSkinModel(int px, int py, int pw, int ph, int width, int height,
                                 int skinTex, boolean slim, float yaw, float pitch, float zoom) {
        int glY = height - (py + ph);
        glViewport(px, glY, pw, ph);
        glEnable(GL_SCISSOR_TEST);
        glScissor(px, glY, pw, ph);
        glClearColor(0.10f, 0.11f, 0.14f, 1f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        float aspect = ph == 0 ? 1f : (float) pw / ph;
        Mat4 projection = Mat4.perspective((float) Math.toRadians(40), aspect, 0.05f, 50f);
        Mat4 view = Mat4.rotationX(pitch).mul(Mat4.translation(0f, -1.0f, -zoom));

        chunkShader.use();
        chunkShader.setMat4("uProj", projection);
        chunkShader.setMat4("uView", view);
        chunkShader.setInt("uTex", 0);
        chunkShader.setFloat("uFogStart", 1e9f);
        chunkShader.setFloat("uFogEnd", 2e9f);
        chunkShader.setFloat("uDayFactor", 1f);
        chunkShader.setFloat("uMinLight", 1f);
        chunkShader.setVec3("uFogColor", 0f, 0f, 0f);
        chunkShader.setVec4("uTint", 1, 1, 1, 0);
        glActiveTexture(GL_TEXTURE0);

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        entityRenderer.renderPlayerPreview(chunkShader, skinTex, slim, yaw);
        glDisable(GL_BLEND);

        glDisable(GL_SCISSOR_TEST);
        glViewport(0, 0, width, height);
    }

    /**
     * Multiplayer chat: the most recent lines stacked bottom-left, plus the
     * in-progress input line (when {@code input} is non-null) on a dark strip.
     */
    public void renderChatOverlay(java.util.List<String> lines, String input,
                                  int width, int height) {
        if (lines.isEmpty() && input == null) {
            return;
        }
        int scale = 2;
        float lineH = 18;
        int maxLines = 8;
        float inputY = height - 64;
        hud.begin(width, height, atlas, font);
        int shown = Math.min(lines.size(), maxLines);
        for (int i = 0; i < shown; i++) {
            String line = lines.get(lines.size() - shown + i);
            float y = inputY - (shown - i + (input != null ? 1 : 0)) * lineH;
            hud.text(line, 6, y, scale, 1f, 1f, 1f, 1f);
        }
        if (input != null) {
            hud.colorQuad(2, inputY - 2, width * 0.6f, lineH, 0f, 0f, 0f, 0.5f);
            hud.text("> " + input + "_", 6, inputY, scale, 1f, 1f, 1f, 1f);
        }
        hud.end();
    }

    public void render(World world, Camera camera, int width, int height, int renderDistanceChunks,
                       World.RayHit highlight, Player player, InventoryScreen inventoryScreen,
                       com.minecraft.client.CreativeScreen creativeScreen,
                       FurnaceScreen furnaceScreen, EnchantScreen enchantScreen,
                       AnvilScreen anvilScreen,
                       com.minecraft.client.ChestScreen chestScreen,
                       com.minecraft.client.TradeScreen tradeScreen,
                       double mouseX, double mouseY,
                       float breakProgress, float partialTick,
                       ItemStack heldItem, float handSwing, float bobPhase, float bobAmount,
                       float eatProgress, String raidTitle, float raidAlpha) {
        com.minecraft.world.Dimension dim = world.dimension;
        float skyR;
        float skyG;
        float skyB;
        float dayFactor;
        if (dim.hasSky) {
            float daylight = world.daylight();
            skyR = (float) MathUtil.lerp(NIGHT_R, SKY_R, daylight);
            skyG = (float) MathUtil.lerp(NIGHT_G, SKY_G, daylight);
            skyB = (float) MathUtil.lerp(NIGHT_B, SKY_B, daylight);
            // Day factor scales sky light only; moonlit night stays dimly visible.
            dayFactor = MIN_AMBIENT + (1 - MIN_AMBIENT) * daylight;

            // Rain darkens and desaturates the sky and drops the ambient light
            // by up to three levels (like night), strongest at full rain.
            float rain = world.rainStrength();
            if (rain > 0f) {
                dayFactor *= (15 - (int) Math.floor(rain * 3)) / 15f;
                float lum = 0.30f * skyR + 0.59f * skyG + 0.11f * skyB;
                float desat = rain * 0.6f;
                float darken = 1f - 0.2f * rain;
                skyR = (float) MathUtil.lerp(skyR, lum, desat) * darken;
                skyG = (float) MathUtil.lerp(skyG, lum, desat) * darken;
                skyB = (float) MathUtil.lerp(skyB, lum, desat) * darken;
            }
            // A lightning flash whitens the sky and floods the world with light.
            float flash = world.skyFlash();
            if (flash > 0f) {
                dayFactor = Math.max(dayFactor, flash);
                skyR = (float) MathUtil.lerp(skyR, 1.0, flash * 0.8);
                skyG = (float) MathUtil.lerp(skyG, 1.0, flash * 0.8);
                skyB = (float) MathUtil.lerp(skyB, 1.0, flash * 0.8);
            }
        } else {
            skyR = dim.fogR;
            skyG = dim.fogG;
            skyB = dim.fogB;
            dayFactor = 1f; // sunless dimensions carry no sky light anyway
        }

        glViewport(0, 0, width, height);
        glClearColor(skyR, skyG, skyB, 1f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        float aspect = height == 0 ? 1f : (float) width / height;
        // Nausea distorts the FOV with a fading sine wobble.
        float fov = fovDegrees;
        if (player.nauseaTicks > 0) {
            nauseaPhase += 0.05f;
            float intensity = Math.min(1f, player.nauseaTicks / 40f);
            fov += (float) Math.sin(nauseaPhase) * 4f * intensity;
        }
        Mat4 projection = Mat4.perspective((float) Math.toRadians(fov), aspect, 0.05f, 1000f);
        Mat4 view = camera.viewMatrix();
        // Frustum from the combined clip matrix, used to cull off-screen chunks.
        frustum.set(projection.mul(view));

        // The Nether and End close the fog in for a claustrophobic feel.
        float fogEnd = (renderDistanceChunks * 16f - 8f) * (dim.hasSky ? 1f : 0.55f);
        float fogStart = fogEnd * 0.6f;

        chunkShader.use();
        chunkShader.setMat4("uProj", projection);
        chunkShader.setMat4("uView", view);
        chunkShader.setInt("uTex", 0);
        chunkShader.setVec3("uFogColor", skyR, skyG, skyB);
        chunkShader.setFloat("uMinLight", dim.minLight);
        chunkShader.setVec4("uTint", 1, 1, 1, 0);
        glActiveTexture(GL_TEXTURE0);

        if (dim.hasSky) {
            drawCelestial(world, camera);
        }

        chunkShader.setFloat("uFogStart", fogStart);
        chunkShader.setFloat("uFogEnd", fogEnd);
        chunkShader.setFloat("uDayFactor", dayFactor);
        atlas.bind();
        // Opaque chunk faces are wound CW when seen from outside, so cull back
        // faces during this pass: a large GPU saving that never removes a
        // visible face (you cannot see the back of an opaque face). Restored
        // afterwards because the other passes emit both windings.
        glEnable(GL_CULL_FACE);
        glFrontFace(GL_CW);
        chunkRenderer.drawOpaque(frustum);
        glDisable(GL_CULL_FACE);
        glFrontFace(GL_CCW);

        entityRenderer.render(chunkShader, world, world.mobs(), world.arrows(), partialTick);
        // The local player's own avatar is only drawn in the third-person views.
        if (!player.perspective.isFirstPerson()) {
            entityRenderer.renderLocalPlayer(chunkShader, world, player, partialTick, handSwing);
        }
        atlas.bind();
        drawXpOrbs(world, partialTick);

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        chunkRenderer.drawTranslucent(frustum);
        glDisable(GL_BLEND);

        // Rain streaks and lightning, between the world and the HUD.
        if (dim.hasSky) {
            drawWeather(world, camera, projection, view);
        }

        if (highlight != null && breakProgress > 0) {
            drawBreakOverlay(highlight, breakProgress);
        }
        if (highlight != null) {
            drawHighlight(projection, view, highlight);
        }

        boolean anyScreen = inventoryScreen.isVisible() || furnaceScreen.isVisible()
                || creativeScreen.isVisible() || enchantScreen.isVisible()
                || anvilScreen.isVisible() || chestScreen.isVisible() || tradeScreen.isVisible();

        // First-person held item, drawn on top of the world after a depth clear.
        // Hidden entirely in the third-person views (the model carries the item).
        if (!anyScreen && heldItem != null && !heldItem.isEmpty()
                && player.perspective.isFirstPerson()) {
            drawHand(heldItem, handSwing, bobPhase, bobAmount, eatProgress, width, height);
        }

        hud.begin(width, height, atlas, font);
        // World-space name tags, billboarded in the HUD pass over each avatar.
        drawNameTags(projection, view, world, player, width, height);
        if (!anyScreen) {
            hud.drawCrosshair(width, height);
        }
        hud.drawHotbar(width, height, player.inventory, player.selectedSlot);
        // Creative hides the health/hunger bars (the player is invincible).
        if (!player.isCreative()) {
            hud.drawHealth(width, height, player.health);
            hud.drawFood(width, height, player.hunger);
            hud.drawArmor(width, height, player.armorPoints());
            if (player.xpLevel > 0 || player.xpTotal > 0) {
                hud.drawXp(width, height, player.xpLevel, Xp.progress(player.xpTotal));
            }
        }
        if (inventoryScreen.isVisible()) {
            inventoryScreen.render(hud, width, height, player, mouseX, mouseY);
        }
        if (creativeScreen.isVisible()) {
            creativeScreen.render(hud, width, height, player.inventory, mouseX, mouseY);
        }
        if (furnaceScreen.isVisible()) {
            furnaceScreen.render(hud, width, height, player.inventory, mouseX, mouseY);
        }
        if (enchantScreen.isVisible()) {
            enchantScreen.render(hud, width, height, player, mouseX, mouseY);
        }
        if (anvilScreen.isVisible()) {
            anvilScreen.render(hud, width, height, player, mouseX, mouseY);
        }
        if (chestScreen.isVisible()) {
            chestScreen.render(hud, width, height, player.inventory, mouseX, mouseY);
        }
        if (tradeScreen.isVisible()) {
            tradeScreen.render(hud, width, height, player, mouseX, mouseY);
        }
        drawStatusEffects(player, width, height);
        if (raidTitle != null && !raidTitle.isEmpty() && raidAlpha > 0f) {
            int scale = HudRenderer.guiScale(width, height) * 2;
            float tw = FontTexture.textWidth(raidTitle) * scale;
            hud.text(raidTitle, (width - tw) / 2f, height / 3f, scale,
                    1f, 0.85f, 0.3f, Math.min(1f, raidAlpha));
        }
        hud.end();
    }

    /**
     * Billboard name tags over every other player, plus the local player in the
     * third-person views. Drawn in the HUD pass by projecting the head position
     * to screen space, so the labels always face the camera and stay upright.
     */
    private void drawNameTags(Mat4 projection, Mat4 view, World world, Player player,
                              int width, int height) {
        Mat4 vp = projection.mul(view);
        for (com.minecraft.entity.Mob mob : world.mobs()) {
            if (mob instanceof com.minecraft.entity.RemotePlayer remote) {
                drawNameTag(vp, remote.name, remote.x, remote.y + remote.height + 0.3, remote.z,
                        width, height);
            }
        }
        if (!player.perspective.isFirstPerson()) {
            drawNameTag(vp, player.name, player.x, player.y + player.height + 0.3, player.z,
                    width, height);
        }
    }

    /** Projects a world point and draws a shadowed label centred over it. */
    private void drawNameTag(Mat4 vp, String name, double wx, double wy, double wz,
                             int width, int height) {
        if (name == null || name.isEmpty()) {
            return;
        }
        float[] m = vp.m;
        float clipX = (float) (m[0] * wx + m[4] * wy + m[8] * wz + m[12]);
        float clipY = (float) (m[1] * wx + m[5] * wy + m[9] * wz + m[13]);
        float clipW = (float) (m[3] * wx + m[7] * wy + m[11] * wz + m[15]);
        if (clipW <= 0.0001f) {
            return; // behind the camera
        }
        float ndcX = clipX / clipW;
        float ndcY = clipY / clipW;
        if (ndcX < -1.3f || ndcX > 1.3f || ndcY < -1.3f || ndcY > 1.3f) {
            return; // off-screen
        }
        float sx = (ndcX * 0.5f + 0.5f) * width;
        float sy = (1f - (ndcY * 0.5f + 0.5f)) * height;
        int scale = HudRenderer.guiScale(width, height);
        float tw = FontTexture.textWidth(name) * scale;
        hud.colorQuad(sx - tw / 2f - 2 * scale, sy - 2 * scale,
                tw + 4 * scale, (FontTexture.GLYPH_HEIGHT + 2) * scale, 0f, 0f, 0f, 0.35f);
        hud.text(name, sx - tw / 2f, sy, scale, 1f, 1f, 1f, 1f);
    }

    /** Small banner icons (top-left) for the player's active status effects. */
    private void drawStatusEffects(Player player, int width, int height) {
        if (player.effects().isEmpty()) {
            return;
        }
        int scale = HudRenderer.guiScale(width, height);
        int i = 0;
        for (var entry : player.effects().entrySet()) {
            com.minecraft.entity.StatusEffect effect = entry.getKey();
            int x = 4 * scale + i * 26 * scale;
            int y = 4 * scale;
            hud.colorQuad(x, y, 22 * scale, 22 * scale, effect.iconR, effect.iconG, effect.iconB, 0.95f);
            hud.colorQuad(x, y, 22 * scale, 2 * scale, 1f, 1f, 1f, 0.5f);
            int seconds = entry.getValue() / 20;
            hud.text(seconds + "s", x + 2 * scale, y + 24 * scale, scale, 1f, 1f, 1f, 1f);
            i++;
        }
    }

    /**
     * Draws the equipped item in the bottom-right of the view: a small 3D cube
     * for blocks, a flat sprite for items. A walk bob sways it gently and the
     * swing arc drops/raises it when breaking, placing or attacking. Geometry
     * lives in a fixed "viewmodel" space, so uView carries the model transform
     * and the world view matrix is ignored.
     */
    private void drawHand(ItemStack held, float swing, float bobPhase, float bobAmount,
                          float eatProgress, int width, int height) {
        glClear(GL_DEPTH_BUFFER_BIT);
        float aspect = height == 0 ? 1f : (float) width / height;
        Mat4 proj = Mat4.perspective((float) Math.toRadians(70), aspect, 0.05f, 10f);

        float bobX = (float) Math.cos(bobPhase) * 0.04f * bobAmount;
        float bobY = -(float) Math.abs(Math.sin(bobPhase)) * 0.04f * bobAmount;
        float sw = (float) Math.sin(swing * Math.PI); // 0 at rest, 1 at mid-swing
        // Eating raises the item toward the mouth over the first half, with a
        // small wobble for the bite.
        float raise = Math.min(1f, eatProgress * 2f);
        float biteWobble = eatProgress > 0 ? (float) Math.sin(eatProgress * Math.PI * 8) * 0.02f : 0f;
        Mat4 model = Mat4.translation(
                        0.56f + bobX - raise * 0.28f,
                        -0.52f + bobY - sw * 0.2f + raise * 0.34f + biteWobble,
                        -0.72f - sw * 0.2f + raise * 0.1f)
                .mul(Mat4.rotationY((float) Math.toRadians(-25)))
                .mul(Mat4.rotationX((float) Math.toRadians(15) + sw * 0.9f + raise * 0.6f));

        chunkShader.use();
        chunkShader.setMat4("uProj", proj);
        chunkShader.setMat4("uView", model);
        chunkShader.setInt("uTex", 0);
        chunkShader.setFloat("uFogStart", 1e9f);
        chunkShader.setFloat("uFogEnd", 2e9f);
        chunkShader.setFloat("uDayFactor", 1f);
        chunkShader.setFloat("uMinLight", 1f); // viewmodel is fully lit
        chunkShader.setVec3("uFogColor", 0f, 0f, 0f);
        chunkShader.setVec4("uTint", 1, 1, 1, 0);
        atlas.bind();

        float[] verts = held.isBlock()
                ? handBlockVerts(BlockRegistry.get(held.id()))
                : handItemVerts(held.id());

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glBindVertexArray(crackVao);
        glBindBuffer(GL_ARRAY_BUFFER, crackVbo);
        FloatBuffer buffer = MemoryUtil.memAllocFloat(verts.length);
        buffer.put(verts).flip();
        glBufferData(GL_ARRAY_BUFFER, buffer, GL_DYNAMIC_DRAW);
        MemoryUtil.memFree(buffer);
        glDrawArrays(GL_TRIANGLES, 0, verts.length / 8);
        glDisable(GL_BLEND);
        glBindVertexArray(0);
    }

    /** Six textured faces of a small cube centered on the origin (held block). */
    private float[] handBlockVerts(Block block) {
        float s = 0.17f;
        int[] order = {0, 1, 2, 0, 2, 3};
        float[] out = new float[6 * 6 * 8];
        int v = 0;
        for (Direction dir : Direction.values()) {
            float[] uv = TextureAtlas.uv(block.tile(dir));
            float[] us = {uv[0], uv[2], uv[2], uv[0]};
            float[] vs = {uv[1], uv[1], uv[3], uv[3]};
            float shade = BlockRenderer.shade(dir);
            float[] corners = BlockRenderer.corners(dir);
            for (int i : order) {
                out[v++] = (corners[i * 3] == 1f ? s : -s);
                out[v++] = (corners[i * 3 + 1] == 1f ? s : -s);
                out[v++] = (corners[i * 3 + 2] == 1f ? s : -s);
                out[v++] = us[i];
                out[v++] = vs[i];
                out[v++] = shade;
                out[v++] = 1f; // sky
                out[v++] = 1f; // block (full bright)
            }
        }
        return out;
    }

    /** A flat double-sided sprite quad for a held item (tool, food, ...). */
    private float[] handItemVerts(int id) {
        Item item = ItemRegistry.get(id);
        int tile = item != null ? item.tile : TextureAtlas.TILE_STICK;
        float[] uv = TextureAtlas.uv(tile);
        float s = 0.24f;
        // Corners (x, y) with their UVs; z=0 plane, drawn front and back.
        float[][] c = {
                {-s, -s, uv[0], uv[3]},
                {s, -s, uv[2], uv[3]},
                {s, s, uv[2], uv[1]},
                {-s, s, uv[0], uv[1]},
        };
        int[] front = {0, 1, 2, 0, 2, 3};
        int[] back = {0, 2, 1, 0, 3, 2};
        float[] out = new float[12 * 8];
        int v = 0;
        for (int i : front) {
            v = putSprite(out, v, c[i], 0.9f);
        }
        for (int i : back) {
            v = putSprite(out, v, c[i], 0.7f);
        }
        return out;
    }

    private int putSprite(float[] out, int v, float[] corner, float shade) {
        out[v++] = corner[0];
        out[v++] = corner[1];
        out[v++] = 0f;
        out[v++] = corner[2];
        out[v++] = corner[3];
        out[v++] = shade;
        out[v++] = 1f;
        out[v++] = 1f;
        return v;
    }

    /** Draws floating XP orbs as small full-bright crossed quads. */
    private void drawXpOrbs(World world, float partialTick) {
        if (world.xpOrbs().isEmpty()) {
            return;
        }
        chunkShader.use();
        chunkShader.setVec4("uTint", 1, 1, 1, 0);
        chunkShader.setFloat("uDayFactor", 1f);
        atlas.bind();
        float[] uv = TextureAtlas.uv(TextureAtlas.TILE_XP_ORB);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glBindVertexArray(crackVao);
        glBindBuffer(GL_ARRAY_BUFFER, crackVbo);
        float s = 0.16f;
        for (XpOrb orb : world.xpOrbs()) {
            float cx = (float) MathUtil.lerp(orb.prevX, orb.x, partialTick);
            float cy = (float) MathUtil.lerp(orb.prevY, orb.y, partialTick);
            float cz = (float) MathUtil.lerp(orb.prevZ, orb.z, partialTick);
            float[] verts = new float[2 * 12 * 8];
            int v = 0;
            v = orbQuad(verts, v, cx - s, cz - s, cx + s, cz + s, cy, cy + 2 * s, uv);
            v = orbQuad(verts, v, cx - s, cz + s, cx + s, cz - s, cy, cy + 2 * s, uv);
            FloatBuffer buffer = MemoryUtil.memAllocFloat(verts.length);
            buffer.put(verts).flip();
            glBufferData(GL_ARRAY_BUFFER, buffer, GL_DYNAMIC_DRAW);
            MemoryUtil.memFree(buffer);
            glDrawArrays(GL_TRIANGLES, 0, verts.length / 8);
        }
        glDisable(GL_BLEND);
        glBindVertexArray(0);
    }

    /** One double-sided vertical quad of an orb; appends 12 vertices. */
    private int orbQuad(float[] out, int v, float ax, float az, float bx, float bz,
                        float y0, float y1, float[] uv) {
        float[][] c = {
                {ax, y0, az, uv[0], uv[3]},
                {bx, y0, bz, uv[2], uv[3]},
                {bx, y1, bz, uv[2], uv[1]},
                {ax, y1, az, uv[0], uv[1]},
        };
        int[] both = {0, 1, 2, 0, 2, 3, 0, 2, 1, 0, 3, 2};
        for (int i : both) {
            out[v++] = c[i][0];
            out[v++] = c[i][1];
            out[v++] = c[i][2];
            out[v++] = c[i][3];
            out[v++] = c[i][4];
            out[v++] = 1f; // shade
            out[v++] = 1f; // sky (full bright)
            out[v++] = 1f; // block
        }
        return v;
    }

    /**
     * Sun and moon: textured quads 400 blocks out along the day-cycle angle,
     * drawn first with depth writes off so the world covers them. The sun
     * rises +X at dawn and sets -X at dusk; the moon is opposite.
     */
    private void drawCelestial(World world, Camera camera) {
        // No fog for the sky pass; the quads carry full block light so they
        // stay bright regardless of the day factor.
        chunkShader.setFloat("uFogStart", 1e9f);
        chunkShader.setFloat("uFogEnd", 2e9f);
        chunkShader.setFloat("uDayFactor", 1f);

        double angle = 2 * Math.PI * world.timeOfDay() / World.DAY_LENGTH;
        float sunX = (float) Math.cos(angle);
        float sunY = (float) Math.sin(angle);

        glDepthMask(false);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        atlas.bind();
        drawSkyQuad(camera, sunX, sunY, 0, 60f, TextureAtlas.TILE_SUN);
        drawSkyQuad(camera, -sunX, -sunY, 0, 42f, TextureAtlas.TILE_MOON);
        glDisable(GL_BLEND);
        glDepthMask(true);
    }

    private void drawSkyQuad(Camera camera, float dirX, float dirY, float dirZ,
                             float size, int tile) {
        if (dirY < -0.35f) {
            return; // well below the horizon
        }
        float dist = 400f;
        float cx = (float) camera.x + dirX * dist;
        float cy = (float) camera.y + dirY * dist;
        float cz = (float) camera.z + dirZ * dist;
        // Basis spanning the quad: world Z and the in-plane perpendicular.
        float b1x = 0, b1y = 0, b1z = 1;
        float b2x = -dirY, b2y = dirX, b2z = 0;

        float[] uv = TextureAtlas.uv(tile);
        float[][] corners = {
                {cx + (-b1x - b2x) * size, cy + (-b1y - b2y) * size, cz + (-b1z - b2z) * size, uv[0], uv[1]},
                {cx + (b1x - b2x) * size, cy + (b1y - b2y) * size, cz + (b1z - b2z) * size, uv[2], uv[1]},
                {cx + (b1x + b2x) * size, cy + (b1y + b2y) * size, cz + (b1z + b2z) * size, uv[2], uv[3]},
                {cx + (-b1x + b2x) * size, cy + (-b1y + b2y) * size, cz + (-b1z + b2z) * size, uv[0], uv[3]},
        };
        int[] order = {0, 1, 2, 0, 2, 3};
        float[] verts = new float[order.length * 8];
        int v = 0;
        for (int corner : order) {
            verts[v++] = corners[corner][0];
            verts[v++] = corners[corner][1];
            verts[v++] = corners[corner][2];
            verts[v++] = corners[corner][3];
            verts[v++] = corners[corner][4];
            verts[v++] = 1f; // shade
            verts[v++] = 0f; // sky
            verts[v++] = 1f; // block: always full bright
        }
        glBindVertexArray(crackVao);
        glBindBuffer(GL_ARRAY_BUFFER, crackVbo);
        FloatBuffer buffer = MemoryUtil.memAllocFloat(verts.length);
        buffer.put(verts).flip();
        glBufferData(GL_ARRAY_BUFFER, buffer, GL_DYNAMIC_DRAW);
        MemoryUtil.memFree(buffer);
        glDrawArrays(GL_TRIANGLES, 0, verts.length / 8);
        glBindVertexArray(0);
    }

    /**
     * Rain streaks and lightning, drawn with the flat line shader between the
     * world and the HUD. Depth testing keeps streaks behind solid geometry;
     * depth writes are off so overlapping streaks blend.
     */
    private void drawWeather(World world, Camera camera, Mat4 projection, Mat4 view) {
        float rain = world.rainStrength();
        java.util.List<LightningBolt> bolts = world.lightningBolts();
        if (rain <= 0.01f && bolts.isEmpty()) {
            return;
        }
        lineShader.use();
        lineShader.setMat4("uProj", projection);
        lineShader.setMat4("uView", view);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDepthMask(false);
        glBindVertexArray(lineVao);
        glBindBuffer(GL_ARRAY_BUFFER, lineVbo);

        if (rain > 0.01f) {
            drawRain(world, camera, rain);
        }
        for (LightningBolt bolt : bolts) {
            drawLightning(bolt);
        }

        glBindVertexArray(0);
        glDepthMask(true);
        glDisable(GL_BLEND);
    }

    /** Falling rain: thin near-vertical lines around the camera. */
    private void drawRain(World world, Camera camera, float rain) {
        if (!rainSeeded) {
            seedRain();
        }
        float camX = (float) camera.x;
        float camY = (float) camera.y;
        float camZ = (float) camera.z;
        lineShader.setVec4("uColor", 0.6f, 0.6f, 0.7f, rain * 0.5f);
        float[] verts = new float[RAIN_STREAKS * 6];
        int v = 0;
        for (int i = 0; i < RAIN_STREAKS; i++) {
            rainY[i] -= RAIN_FALL;
            if (rainY[i] < -2f) {
                rainY[i] += 12f; // wrap back to the top of the band
            }
            float wx = camX + rainDx[i];
            float wy = camY + rainY[i];
            float wz = camZ + rainDz[i];
            // Only rain where the sky is open above the streak.
            if (!skyClearAbove(world, wx, wy, wz)) {
                continue;
            }
            verts[v++] = wx;
            verts[v++] = wy;
            verts[v++] = wz;
            verts[v++] = wx;
            verts[v++] = wy + 0.8f;
            verts[v++] = wz;
        }
        if (v > 0) {
            uploadLines(verts, v);
        }
    }

    /** True when no solid block sits within five blocks above the streak. */
    private boolean skyClearAbove(World world, float x, float y, float z) {
        int bx = MathUtil.floor(x);
        int bz = MathUtil.floor(z);
        int top = MathUtil.floor(y) + 1;
        for (int by = top; by <= top + 5; by++) {
            if (BlockRegistry.get(world.getBlockId(bx, by, bz)).solid) {
                return false;
            }
        }
        return true;
    }

    /** Seeds the rain streak field once with deterministic offsets. */
    private void seedRain() {
        java.util.Random r = new java.util.Random(0x9A1F2C3DL);
        for (int i = 0; i < RAIN_STREAKS; i++) {
            rainDx[i] = (r.nextFloat() * 2f - 1f) * RAIN_RADIUS;
            rainDz[i] = (r.nextFloat() * 2f - 1f) * RAIN_RADIUS;
            rainY[i] = r.nextFloat() * 12f - 2f;
        }
        rainSeeded = true;
    }

    /** A single lightning bolt: a bright jagged line strip, fading with age. */
    private void drawLightning(LightningBolt bolt) {
        if (bolt.path.size() < 2) {
            return;
        }
        float alpha = 0.6f + 0.4f * bolt.flash();
        lineShader.setVec4("uColor", 1f, 1f, 0.9f, alpha);
        float[] verts = new float[(bolt.path.size() - 1) * 6];
        int v = 0;
        for (int i = 0; i < bolt.path.size() - 1; i++) {
            int[] a = bolt.path.get(i);
            int[] b = bolt.path.get(i + 1);
            verts[v++] = a[0] + 0.5f;
            verts[v++] = a[1] + 0.5f;
            verts[v++] = a[2] + 0.5f;
            verts[v++] = b[0] + 0.5f;
            verts[v++] = b[1] + 0.5f;
            verts[v++] = b[2] + 0.5f;
        }
        uploadLines(verts, v);
    }

    /** Uploads {@code count} floats to the bound line VBO and draws as lines. */
    private void uploadLines(float[] verts, int count) {
        FloatBuffer buffer = MemoryUtil.memAllocFloat(count);
        buffer.put(verts, 0, count).flip();
        glBufferData(GL_ARRAY_BUFFER, buffer, GL_DYNAMIC_DRAW);
        MemoryUtil.memFree(buffer);
        glDrawArrays(GL_LINES, 0, count / 3);
    }

    /**
     * Draws the crack texture over all six faces of the block being mined.
     * Relies on the chunk shader's uniforms still being bound from the chunk
     * pass earlier in the same frame.
     */
    private void drawBreakOverlay(World.RayHit hit, float progress) {
        int stage = Math.min(9, (int) (progress * 10));
        float[] uv = TextureAtlas.uv(TextureAtlas.TILE_CRACK_0 + stage);
        float e = 0.004f;
        float x0 = hit.x() - e;
        float y0 = hit.y() - e;
        float z0 = hit.z() - e;
        float x1 = hit.x() + 1 + e;
        float y1 = hit.y() + 1 + e;
        float z1 = hit.z() + 1 + e;

        // Each face: four corners in (x, y, z) order matching the UV rect.
        float[][] faces = {
                {x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1}, // up
                {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}, // down
                {x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0}, // north (-z)
                {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1}, // south (+z)
                {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0}, // west (-x)
                {x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0}, // east (+x)
        };
        float[] us = {uv[0], uv[2], uv[2], uv[0]};
        float[] vs = {uv[3], uv[3], uv[1], uv[1]};
        int[] order = {0, 1, 2, 0, 2, 3};

        float[] verts = new float[faces.length * 6 * 8];
        int v = 0;
        for (float[] face : faces) {
            for (int corner : order) {
                verts[v++] = face[corner * 3];
                verts[v++] = face[corner * 3 + 1];
                verts[v++] = face[corner * 3 + 2];
                verts[v++] = us[corner];
                verts[v++] = vs[corner];
                verts[v++] = 1f; // shade
                verts[v++] = 0f; // sky
                verts[v++] = 1f; // block: full bright overlay
            }
        }

        chunkShader.use();
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glBindVertexArray(crackVao);
        glBindBuffer(GL_ARRAY_BUFFER, crackVbo);
        FloatBuffer buffer = MemoryUtil.memAllocFloat(verts.length);
        buffer.put(verts).flip();
        glBufferData(GL_ARRAY_BUFFER, buffer, GL_DYNAMIC_DRAW);
        MemoryUtil.memFree(buffer);
        glDrawArrays(GL_TRIANGLES, 0, verts.length / 8);
        glDisable(GL_BLEND);
    }

    private void drawHighlight(Mat4 projection, Mat4 view, World.RayHit hit) {
        float e = 0.003f;
        float x0 = hit.x() - e;
        float y0 = hit.y() - e;
        float z0 = hit.z() - e;
        float x1 = hit.x() + 1 + e;
        float y1 = hit.y() + 1 + e;
        float z1 = hit.z() + 1 + e;
        float[] lines = {
                // Bottom rectangle.
                x0, y0, z0, x1, y0, z0,
                x1, y0, z0, x1, y0, z1,
                x1, y0, z1, x0, y0, z1,
                x0, y0, z1, x0, y0, z0,
                // Top rectangle.
                x0, y1, z0, x1, y1, z0,
                x1, y1, z0, x1, y1, z1,
                x1, y1, z1, x0, y1, z1,
                x0, y1, z1, x0, y1, z0,
                // Verticals.
                x0, y0, z0, x0, y1, z0,
                x1, y0, z0, x1, y1, z0,
                x1, y0, z1, x1, y1, z1,
                x0, y0, z1, x0, y1, z1,
        };
        lineShader.use();
        lineShader.setMat4("uProj", projection);
        lineShader.setMat4("uView", view);
        lineShader.setVec4("uColor", 0.05f, 0.05f, 0.05f, 0.7f);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glBindVertexArray(lineVao);
        glBindBuffer(GL_ARRAY_BUFFER, lineVbo);
        FloatBuffer buffer = MemoryUtil.memAllocFloat(lines.length);
        buffer.put(lines).flip();
        glBufferData(GL_ARRAY_BUFFER, buffer, GL_DYNAMIC_DRAW);
        MemoryUtil.memFree(buffer);
        glDrawArrays(GL_LINES, 0, lines.length / 3);
        glDisable(GL_BLEND);
    }

    public void dispose() {
        chunkRenderer.dispose();
        entityRenderer.dispose();
        hud.dispose();
        atlas.dispose();
        font.dispose();
        chunkShader.dispose();
        lineShader.dispose();
        glDeleteVertexArrays(lineVao);
        glDeleteBuffers(lineVbo);
        glDeleteVertexArrays(crackVao);
        glDeleteBuffers(crackVbo);
    }
}
