package com.minecraft.render;

import com.minecraft.entity.Arrow;
import com.minecraft.entity.Mob;
import com.minecraft.entity.RemotePlayer;
import com.minecraft.entity.mob.Chicken;
import com.minecraft.entity.mob.Cow;
import com.minecraft.entity.mob.Creeper;
import com.minecraft.entity.mob.Pig;
import com.minecraft.entity.mob.Sheep;
import com.minecraft.entity.mob.Skeleton;
import com.minecraft.entity.mob.Slime;
import com.minecraft.entity.mob.Spider;
import com.minecraft.entity.mob.Zombie;
import com.minecraft.entity.mob.ZombiePigman;
import com.minecraft.texture.generated.MobSkins;
import com.minecraft.texture.generated.PlayerSkin;
import com.minecraft.util.MathUtil;
import com.minecraft.world.World;
import org.lwjgl.system.MemoryUtil;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_NEAREST;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_RGBA8;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER;
import static org.lwjgl.opengl.GL11.GL_TRIANGLES;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glBindTexture;
import static org.lwjgl.opengl.GL11.glDeleteTextures;
import static org.lwjgl.opengl.GL11.glDrawArrays;
import static org.lwjgl.opengl.GL11.glGenTextures;
import static org.lwjgl.opengl.GL11.glTexImage2D;
import static org.lwjgl.opengl.GL11.glTexParameteri;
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
 * Classic box-model mob rendering. Parts are posed on the CPU each frame
 * (rotate about pivot, body yaw, death roll, creeper swell) and streamed to
 * one dynamic VBO in the chunk shader's vertex format, so mobs share the
 * world's lighting, fog and tint uniforms.
 */
public class EntityRenderer {

    /** Matches the chunk mesh face shades (up/down/z/x). */
    private static final float SHADE_UP = 1.0f;
    private static final float SHADE_DOWN = 0.5f;
    private static final float SHADE_Z = 0.8f;
    private static final float SHADE_X = 0.6f;

    private static final float PX = 1f / 16f;

    /** One posable cuboid: baked local vertices plus a pivot and pose. */
    private static final class Part {
        final float[] base; // x,y,z,u,v,shade per vertex, pivot-relative
        final float pivotX, pivotY, pivotZ;
        float rotX, rotY, rotZ;

        Part(float[] base, float pivotXPx, float pivotYPx, float pivotZPx) {
            this.base = base;
            this.pivotX = pivotXPx * PX;
            this.pivotY = pivotYPx * PX;
            this.pivotZ = pivotZPx * PX;
        }
    }

    /** Baked geometry stores 6 floats; output adds sky + block light. */
    private static final int BASE_FLOATS = 6;
    private static final int FLOATS_PER_VERTEX = 8;

    private Part[] humanoid;   // head, body, rArm, lArm, rLeg, lLeg
    /** Modern 64x64 player model: head, body, rArm, lArm, rLeg, lLeg, hat. */
    private Part[] playerModel;
    private Part[] playerModelSlim;
    private Part[] skeletonModel;
    private Part[] creeperModel; // head, body, legFL, legFR, legBL, legBR
    private Part[] pigModel;     // head, body, legFL, legFR, legBL, legBR
    private Part[] mammalModel;  // cow/sheep: head, body, 4 legs
    private Part[] chickenModel; // head, body, legL, legR, wingL, wingR
    private Part[] spiderModel;  // head, body, leg0..leg7
    private Part[] slimeModel;   // single cube
    private float[] arrowModel;  // two crossed quads, local, facing -Z

    private int vao;
    private int vbo;
    private int zombieTex;
    /** Procedural default skin, used until a custom skin is supplied. */
    private int defaultPlayerTex;
    private int skeletonTex;
    private int creeperTex;
    private int pigTex;
    private int pigmanTex;
    private int cowTex;
    private int sheepTex;
    private int chickenTex;
    private int spiderTex;
    private int slimeTex;
    private int arrowTex;
    private int villagerTex;
    private int golemTex;
    private int pillagerTex;
    private int vindicatorTex;
    private int zombieVillagerTex;

    private float[] scratch = new float[7 * 36 * FLOATS_PER_VERTEX];

    /** A live GL skin texture keyed by player (name, or "local"), with version. */
    private static final class CachedSkin {
        int tex;
        int version;
    }

    private final Map<String, CachedSkin> skinCache = new HashMap<>();

    public void init() {
        vao = glGenVertexArrays();
        vbo = glGenBuffers();
        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        int stride = FLOATS_PER_VERTEX * Float.BYTES;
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

        zombieTex = upload(MobSkins.zombie());
        defaultPlayerTex = uploadSkin(PlayerSkin.defaultPixels());
        skeletonTex = upload(MobSkins.skeleton());
        creeperTex = upload(MobSkins.creeper());
        pigTex = upload(MobSkins.pig());
        pigmanTex = upload(MobSkins.zombiePigman());
        cowTex = upload(MobSkins.cow());
        sheepTex = upload(MobSkins.sheep());
        chickenTex = upload(MobSkins.chicken());
        spiderTex = upload(MobSkins.spider());
        slimeTex = upload(MobSkins.slime());
        arrowTex = upload(MobSkins.arrow());
        villagerTex = upload(MobSkins.villager());
        golemTex = upload(MobSkins.ironGolem());
        pillagerTex = upload(MobSkins.pillager());
        vindicatorTex = upload(MobSkins.vindicator());
        zombieVillagerTex = upload(MobSkins.zombieVillager());

        humanoid = new Part[]{
                new Part(box(0, 0, -4, 0, -4, 8, 8, 8), 0, 24, 0),
                new Part(box(16, 16, -4, -12, -2, 8, 12, 4), 0, 24, 0),
                new Part(box(40, 16, -3, -10, -2, 4, 12, 4), -5, 22, 0),
                new Part(box(40, 16, -1, -10, -2, 4, 12, 4), 5, 22, 0),
                new Part(box(0, 16, -2, -12, -2, 4, 12, 4), -2, 12, 0),
                new Part(box(0, 16, -2, -12, -2, 4, 12, 4), 2, 12, 0),
        };
        // Modern 64x64 player model: separate left limbs and a hat overlay.
        Part head = new Part(box(0, 0, -4, 0, -4, 8, 8, 8), 0, 24, 0);
        Part body = new Part(box(16, 16, -4, -12, -2, 8, 12, 4), 0, 24, 0);
        Part rLeg = new Part(box(0, 16, -2, -12, -2, 4, 12, 4), -2, 12, 0);
        Part lLeg = new Part(box(16, 48, -2, -12, -2, 4, 12, 4), 2, 12, 0);
        Part hat = new Part(boxInflated(32, 0, -4, 0, -4, 8, 8, 8, 0.5f), 0, 24, 0);
        playerModel = new Part[]{
                head, body,
                new Part(box(40, 16, -3, -10, -2, 4, 12, 4), -5, 22, 0), // right arm 4px
                new Part(box(32, 48, -1, -10, -2, 4, 12, 4), 5, 22, 0),  // left arm 4px
                rLeg, lLeg, hat,
        };
        playerModelSlim = new Part[]{
                head, body,
                new Part(box(40, 16, -2, -10, -2, 3, 12, 4), -5, 22, 0), // right arm 3px
                new Part(box(32, 48, -1, -10, -2, 3, 12, 4), 5, 22, 0),  // left arm 3px
                rLeg, lLeg, hat,
        };
        skeletonModel = new Part[]{
                new Part(box(0, 0, -4, 0, -4, 8, 8, 8), 0, 24, 0),
                new Part(box(16, 16, -4, -12, -2, 8, 12, 4), 0, 24, 0),
                new Part(box(40, 16, -1, -10, -1, 2, 12, 2), -5, 22, 0),
                new Part(box(40, 16, -1, -10, -1, 2, 12, 2), 5, 22, 0),
                new Part(box(0, 16, -1, -12, -1, 2, 12, 2), -2, 12, 0),
                new Part(box(0, 16, -1, -12, -1, 2, 12, 2), 2, 12, 0),
        };
        creeperModel = new Part[]{
                new Part(box(0, 0, -4, 0, -4, 8, 8, 8), 0, 18, 0),
                new Part(box(16, 16, -4, -12, -2, 8, 12, 4), 0, 18, 0),
                new Part(box(0, 16, -2, -6, -2, 4, 6, 4), -2, 6, -2),
                new Part(box(0, 16, -2, -6, -2, 4, 6, 4), 2, 6, -2),
                new Part(box(0, 16, -2, -6, -2, 4, 6, 4), -2, 6, 2),
                new Part(box(0, 16, -2, -6, -2, 4, 6, 4), 2, 6, 2),
        };
        pigModel = new Part[]{
                new Part(box(0, 0, -4, -4, -8, 8, 8, 8), 0, 10, -8),
                new Part(box(0, 16, -5, -4, -8, 10, 8, 16), 0, 10, 0),
                new Part(box(0, 40, -2, -6, -2, 4, 6, 4), -3, 6, -5),
                new Part(box(0, 40, -2, -6, -2, 4, 6, 4), 3, 6, -5),
                new Part(box(0, 40, -2, -6, -2, 4, 6, 4), -3, 6, 5),
                new Part(box(0, 40, -2, -6, -2, 4, 6, 4), 3, 6, 5),
        };
        mammalModel = new Part[]{
                new Part(box(0, 0, -3, -3, -6, 6, 6, 6), 0, 14, -6),
                new Part(box(0, 16, -4, -5, -6, 8, 10, 12), 0, 13, 0),
                new Part(box(0, 40, -2, -8, -2, 4, 8, 4), -2, 8, -4),
                new Part(box(0, 40, -2, -8, -2, 4, 8, 4), 2, 8, -4),
                new Part(box(0, 40, -2, -8, -2, 4, 8, 4), -2, 8, 4),
                new Part(box(0, 40, -2, -8, -2, 4, 8, 4), 2, 8, 4),
        };
        chickenModel = new Part[]{
                new Part(box(0, 0, -2, -2, -3, 4, 4, 3), 0, 9, -2),
                new Part(box(0, 16, -3, 0, -3, 6, 8, 6), 0, 3, 0),
                new Part(box(26, 0, -1, -3, -1, 2, 3, 2), -2, 3, 0),
                new Part(box(26, 0, -1, -3, -1, 2, 3, 2), 2, 3, 0),
                new Part(box(24, 16, -1, -4, -3, 1, 4, 6), -3, 8, 0),
                new Part(box(24, 16, 0, -4, -3, 1, 4, 6), 3, 8, 0),
        };
        spiderModel = new Part[]{
                new Part(box(0, 0, -4, -4, -8, 8, 8, 8), 0, 5, -3),
                new Part(box(0, 18, -5, -4, 0, 10, 8, 12), 0, 5, 3),
                new Part(box(0, 40, 0, -1, -1, 10, 2, 2), 4, 5, -3),
                new Part(box(0, 40, 0, -1, -1, 10, 2, 2), 4, 5, -1),
                new Part(box(0, 40, 0, -1, -1, 10, 2, 2), 4, 5, 1),
                new Part(box(0, 40, 0, -1, -1, 10, 2, 2), 4, 5, 3),
                new Part(box(0, 40, 0, -1, -1, 10, 2, 2), -4, 5, -3),
                new Part(box(0, 40, 0, -1, -1, 10, 2, 2), -4, 5, -1),
                new Part(box(0, 40, 0, -1, -1, 10, 2, 2), -4, 5, 1),
                new Part(box(0, 40, 0, -1, -1, 10, 2, 2), -4, 5, 3),
        };
        slimeModel = new Part[]{
                new Part(box(0, 0, -4, 0, -4, 8, 8, 8), 0, 0, 0),
        };
        arrowModel = buildArrow();
    }

    private static int upload(BufferedImage image) {
        int size = image.getWidth();
        int[] argb = image.getRGB(0, 0, size, size, null, 0, size);
        ByteBuffer buffer = MemoryUtil.memAlloc(size * size * 4);
        for (int pixel : argb) {
            buffer.put((byte) ((pixel >> 16) & 0xFF));
            buffer.put((byte) ((pixel >> 8) & 0xFF));
            buffer.put((byte) (pixel & 0xFF));
            buffer.put((byte) ((pixel >> 24) & 0xFF));
        }
        buffer.flip();
        int tex = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, tex);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, size, size, 0, GL_RGBA, GL_UNSIGNED_BYTE, buffer);
        MemoryUtil.memFree(buffer);
        return tex;
    }

    /** Packs 64x64 ARGB pixels into a fresh GL texture (point-sampled). */
    private static int uploadSkin(int[] pixels) {
        int tex = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, tex);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        updateSkin(tex, pixels);
        return tex;
    }

    /** Re-uploads 64x64 ARGB pixels into an existing skin texture. */
    private static void updateSkin(int tex, int[] pixels) {
        int size = PlayerSkin.SIZE;
        ByteBuffer buffer = MemoryUtil.memAlloc(size * size * 4);
        for (int pixel : pixels) {
            buffer.put((byte) ((pixel >> 16) & 0xFF));
            buffer.put((byte) ((pixel >> 8) & 0xFF));
            buffer.put((byte) (pixel & 0xFF));
            buffer.put((byte) ((pixel >> 24) & 0xFF));
        }
        buffer.flip();
        glBindTexture(GL_TEXTURE_2D, tex);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, size, size, 0, GL_RGBA, GL_UNSIGNED_BYTE, buffer);
        MemoryUtil.memFree(buffer);
    }

    /**
     * Returns a GL texture for the given skin, uploading or refreshing it lazily.
     * {@code pixels == null} falls back to the procedural default; otherwise the
     * cache is keyed by player and re-uploaded whenever {@code version} changes.
     */
    public int resolveSkin(String key, int[] pixels, int version) {
        if (pixels == null) {
            return defaultPlayerTex;
        }
        CachedSkin cached = skinCache.get(key);
        if (cached == null) {
            cached = new CachedSkin();
            cached.tex = uploadSkin(pixels);
            cached.version = version;
            skinCache.put(key, cached);
        } else if (cached.version != version) {
            updateSkin(cached.tex, pixels);
            cached.version = version;
        }
        return cached.tex;
    }

    /**
     * Cuboid vertices in pivot-relative pixel coords with the MobSkins UV
     * layout (top/bottom along the top row, -x/-z/+x/+z below).
     */
    private static float[] box(int u, int v, float x0px, float y0px, float z0px, int w, int h, int d) {
        float x0 = x0px * PX;
        float y0 = y0px * PX;
        float z0 = z0px * PX;
        float x1 = x0 + w * PX;
        float y1 = y0 + h * PX;
        float z1 = z0 + d * PX;
        float tex = MobSkins.SIZE;

        // Each face: four corners (TL, TR, BR, BL in texture space) + UV rect.
        float[][] quads = {
                // top (+y): u+d,v
                {x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1,
                        u + d, v, u + d + w, v + d, SHADE_UP},
                // bottom (-y): u+d+w,v
                {x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0,
                        u + d + w, v, u + d + w + w, v + d, SHADE_DOWN},
                // front (-z): u+d,v+d
                {x0, y1, z0, x1, y1, z0, x1, y0, z0, x0, y0, z0,
                        u + d, v + d, u + d + w, v + d + h, SHADE_Z},
                // back (+z): u+d+w+d,v+d
                {x1, y1, z1, x0, y1, z1, x0, y0, z1, x1, y0, z1,
                        u + d + w + d, v + d, u + d + w + d + w, v + d + h, SHADE_Z},
                // right (-x): u,v+d
                {x0, y1, z1, x0, y1, z0, x0, y0, z0, x0, y0, z1,
                        u, v + d, u + d, v + d + h, SHADE_X},
                // left (+x): u+d+w,v+d
                {x1, y1, z0, x1, y1, z1, x1, y0, z1, x1, y0, z0,
                        u + d + w, v + d, u + d + w + d, v + d + h, SHADE_X},
        };

        float[] out = new float[6 * 6 * BASE_FLOATS];
        int o = 0;
        for (float[] q : quads) {
            float u0 = q[12] / tex;
            float v0 = q[13] / tex;
            float u1 = q[14] / tex;
            float v1 = q[15] / tex;
            float shade = q[16];
            float[] us = {u0, u1, u1, u0};
            float[] vs = {v0, v0, v1, v1};
            int[] order = {0, 1, 2, 0, 2, 3};
            for (int corner : order) {
                out[o++] = q[corner * 3];
                out[o++] = q[corner * 3 + 1];
                out[o++] = q[corner * 3 + 2];
                out[o++] = us[corner];
                out[o++] = vs[corner];
                out[o++] = shade;
            }
        }
        return out;
    }

    /**
     * Like {@link #box} but inflates the geometry outward by {@code inflate}
     * pixels on every face while keeping the original UV rects — used for the
     * hat overlay layer, which floats just outside the head (vanilla 0.5px).
     */
    private static float[] boxInflated(int u, int v, float x0px, float y0px, float z0px,
                                       int w, int h, int d, float inflate) {
        float x0 = (x0px - inflate) * PX;
        float y0 = (y0px - inflate) * PX;
        float z0 = (z0px - inflate) * PX;
        float x1 = (x0px + w + inflate) * PX;
        float y1 = (y0px + h + inflate) * PX;
        float z1 = (z0px + d + inflate) * PX;
        float tex = MobSkins.SIZE;

        float[][] quads = {
                {x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1,
                        u + d, v, u + d + w, v + d, SHADE_UP},
                {x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0,
                        u + d + w, v, u + d + w + w, v + d, SHADE_DOWN},
                {x0, y1, z0, x1, y1, z0, x1, y0, z0, x0, y0, z0,
                        u + d, v + d, u + d + w, v + d + h, SHADE_Z},
                {x1, y1, z1, x0, y1, z1, x0, y0, z1, x1, y0, z1,
                        u + d + w + d, v + d, u + d + w + d + w, v + d + h, SHADE_Z},
                {x0, y1, z1, x0, y1, z0, x0, y0, z0, x0, y0, z1,
                        u, v + d, u + d, v + d + h, SHADE_X},
                {x1, y1, z0, x1, y1, z1, x1, y0, z1, x1, y0, z0,
                        u + d + w, v + d, u + d + w + d, v + d + h, SHADE_X},
        };

        float[] out = new float[6 * 6 * BASE_FLOATS];
        int o = 0;
        for (float[] q : quads) {
            float u0 = q[12] / tex;
            float v0 = q[13] / tex;
            float u1 = q[14] / tex;
            float v1 = q[15] / tex;
            float shade = q[16];
            float[] us = {u0, u1, u1, u0};
            float[] vs = {v0, v0, v1, v1};
            int[] order = {0, 1, 2, 0, 2, 3};
            for (int corner : order) {
                out[o++] = q[corner * 3];
                out[o++] = q[corner * 3 + 1];
                out[o++] = q[corner * 3 + 2];
                out[o++] = us[corner];
                out[o++] = vs[corner];
                out[o++] = shade;
            }
        }
        return out;
    }

    /** Two crossed quads along -Z, textured with the 12x3 arrow strip. */
    private static float[] buildArrow() {
        float half = 6 * PX;     // length 12 px
        float fin = 2.5f * PX;
        float tex = MobSkins.SIZE;
        float u0 = 0, v0 = 0, u1 = 12 / tex, v1 = 3 / tex;
        float[][] quads = {
                // vertical fin (x = 0 plane); tip (u0) toward -Z
                {0, fin, -half, 0, fin, half, 0, -fin, half, 0, -fin, -half, SHADE_Z},
                // horizontal fin (y = 0 plane)
                {-fin, 0, -half, -fin, 0, half, fin, 0, half, fin, 0, -half, SHADE_UP},
        };
        float[] us = {u0, u1, u1, u0};
        float[] vs = {v0, v0, v1, v1};
        int[] order = {0, 1, 2, 0, 2, 3};
        float[] out = new float[quads.length * 6 * BASE_FLOATS];
        int o = 0;
        for (float[] q : quads) {
            for (int corner : order) {
                out[o++] = q[corner * 3];
                out[o++] = q[corner * 3 + 1];
                out[o++] = q[corner * 3 + 2];
                out[o++] = us[corner];
                out[o++] = vs[corner];
                out[o++] = q[12];
            }
        }
        return out;
    }

    /**
     * Draws all mobs and arrows. Expects the chunk shader bound with
     * projection, view, fog and ambient uniforms already set; sets uTint
     * per entity and leaves it at (1,1,1,0).
     */
    public void render(Shader shader, World world, List<Mob> mobs, List<Arrow> arrows, float partialTick) {
        glBindVertexArray(vao);
        for (Mob mob : mobs) {
            renderMob(shader, world, mob, partialTick);
        }
        if (!arrows.isEmpty()) {
            shader.setVec4("uTint", 1, 1, 1, 0);
            glBindTexture(GL_TEXTURE_2D, arrowTex);
            for (Arrow arrow : arrows) {
                renderArrow(world, arrow, partialTick);
            }
        }
        shader.setVec4("uTint", 1, 1, 1, 0);
        glBindVertexArray(0);
    }

    /** Light sampled at an entity's centre, packed as {sky, block} in 0-1. */
    private static void sampleLight(World world, double x, double y, double z, float[] out) {
        int bx = MathUtil.floor(x);
        int by = MathUtil.floor(y);
        int bz = MathUtil.floor(z);
        out[0] = world.getSkyLight(bx, by, bz) / 15f;
        out[1] = world.getBlockLight(bx, by, bz) / 15f;
    }

    private final float[] light = new float[2];

    private void renderMob(Shader shader, World world, Mob mob, float partialTick) {
        if (mob instanceof RemotePlayer remote) {
            renderRemotePlayer(shader, world, remote, partialTick);
            return;
        }
        Part[] model;
        int texture;
        float swing = mob.limbSwing;
        float amount = mob.limbSwingAmount;
        float legSwing = (float) Math.sin(swing) * 0.75f * amount;

        if (mob instanceof com.minecraft.entity.mob.ZombieVillager) {
            // Must precede Zombie (ZombieVillager extends Zombie).
            model = humanoid;
            texture = zombieVillagerTex;
            poseHumanoid(model, mob, legSwing, true);
        } else if (mob instanceof com.minecraft.entity.mob.Villager) {
            model = humanoid;
            texture = villagerTex;
            poseHumanoid(model, mob, legSwing, false);
        } else if (mob instanceof com.minecraft.entity.mob.IronGolem) {
            model = humanoid;
            texture = golemTex;
            poseHumanoid(model, mob, legSwing, false);
        } else if (mob instanceof com.minecraft.entity.mob.Pillager) {
            model = humanoid;
            texture = pillagerTex;
            poseHumanoid(model, mob, legSwing, false);
        } else if (mob instanceof com.minecraft.entity.mob.Vindicator) {
            model = humanoid;
            texture = vindicatorTex;
            poseHumanoid(model, mob, legSwing, false);
        } else if (mob instanceof Zombie) {
            model = humanoid;
            texture = zombieTex;
            poseHumanoid(model, mob, legSwing, true);
        } else if (mob instanceof Skeleton) {
            model = skeletonModel;
            texture = skeletonTex;
            poseHumanoid(model, mob, legSwing, true);
        } else if (mob instanceof ZombiePigman) {
            model = humanoid;
            texture = pigmanTex;
            poseHumanoid(model, mob, legSwing, true);
        } else if (mob instanceof Creeper) {
            model = creeperModel;
            texture = creeperTex;
            poseQuadruped(model, mob, legSwing);
        } else if (mob instanceof Pig) {
            model = pigModel;
            texture = pigTex;
            poseQuadruped(model, mob, legSwing);
        } else if (mob instanceof Cow) {
            model = mammalModel;
            texture = cowTex;
            poseQuadruped(model, mob, legSwing);
        } else if (mob instanceof Sheep) {
            model = mammalModel;
            texture = sheepTex;
            poseQuadruped(model, mob, legSwing);
        } else if (mob instanceof Chicken) {
            model = chickenModel;
            texture = chickenTex;
            poseChicken(model, mob, legSwing);
        } else if (mob instanceof Spider) {
            model = spiderModel;
            texture = spiderTex;
            poseSpider(model, mob);
        } else if (mob instanceof Slime) {
            model = slimeModel;
            texture = slimeTex;
        } else {
            return;
        }

        float bodyYaw = MathUtil.lerpAngle(mob.prevYaw, mob.yaw, partialTick);
        float headYaw = MathUtil.lerpAngle(mob.prevHeadYaw, mob.headYaw, partialTick);
        model[0].rotY = -MathUtil.wrapAngle(headYaw - bodyYaw);
        // headPitch is camera-convention (+ = down); model rotX tilts up.
        model[0].rotX = -mob.headPitch;

        // Corpses tip over sideways during the 20-tick death animation.
        float deathRoll = 0;
        if (mob.deathTime > 0) {
            deathRoll = (float) (Math.sqrt(Math.min((mob.deathTime + partialTick) / 12f, 1f))
                    * (Math.PI / 2));
        }

        float scaleXZ = 1;
        float scaleY = 1;
        float whiteMix = 0;
        if (mob instanceof Slime slime) {
            float s = slime.size * 1.2f;
            scaleXZ = s;
            scaleY = s;
        }
        if (mob instanceof Creeper creeper) {
            float fuse = MathUtil.clamp(
                    (float) MathUtil.lerp(creeper.prevFuse, creeper.fuse, partialTick)
                            / Creeper.FUSE_TICKS, 0f, 1f);
            scaleXZ = 1 + fuse * 0.3f;
            scaleY = 1 + fuse * 0.12f;
            whiteMix = (creeper.fuse & 2) == 0 ? fuse * 0.7f : fuse * 0.25f;
        }
        if (mob instanceof com.minecraft.entity.mob.IronGolem) {
            scaleXZ = 1.7f;
            scaleY = 1.5f;
        }

        if (mob.hurtTime > 0 || mob.deathTime > 0) {
            shader.setVec4("uTint", 1f, 0.4f, 0.4f, 0);
        } else {
            shader.setVec4("uTint", 1, 1, 1, whiteMix);
        }

        double ix = MathUtil.lerp(mob.prevX, mob.x, partialTick);
        double iy = MathUtil.lerp(mob.prevY, mob.y, partialTick);
        double iz = MathUtil.lerp(mob.prevZ, mob.z, partialTick);
        sampleLight(world, ix, iy + mob.height * 0.5, iz, light);

        int floats = model.length * 36 * FLOATS_PER_VERTEX;
        if (scratch.length < floats) {
            scratch = new float[floats];
        }
        int o = 0;
        float cosYaw = (float) Math.cos(-bodyYaw);
        float sinYaw = (float) Math.sin(-bodyYaw);
        float cosRoll = (float) Math.cos(deathRoll);
        float sinRoll = (float) Math.sin(deathRoll);

        for (Part part : model) {
            float cx = (float) Math.cos(part.rotX);
            float sx = (float) Math.sin(part.rotX);
            float cy = (float) Math.cos(part.rotY);
            float sy = (float) Math.sin(part.rotY);
            float cz = (float) Math.cos(part.rotZ);
            float sz = (float) Math.sin(part.rotZ);
            float[] base = part.base;
            for (int i = 0; i < base.length; i += BASE_FLOATS) {
                float x = base[i];
                float y = base[i + 1];
                float z = base[i + 2];
                // Pitch (X), then roll (Z), then part yaw (Y), about the pivot.
                float yp = cx * y - sx * z;
                float z1 = sx * y + cx * z;
                float x0 = cz * x - sz * yp;
                float y1 = sz * x + cz * yp;
                float x1 = cy * x0 + sy * z1;
                float z2 = -sy * x0 + cy * z1;
                // Into model space.
                x1 += part.pivotX;
                y1 += part.pivotY;
                float z3 = z2 + part.pivotZ;
                // Creeper swell.
                x1 *= scaleXZ;
                z3 *= scaleXZ;
                y1 *= scaleY;
                // Death roll about Z, then body yaw into world space.
                float xr = cosRoll * x1 - sinRoll * y1;
                float yr = sinRoll * x1 + cosRoll * y1;
                float xw = cosYaw * xr + sinYaw * z3;
                float zw = -sinYaw * xr + cosYaw * z3;

                scratch[o++] = (float) (ix + xw);
                scratch[o++] = (float) (iy + yr);
                scratch[o++] = (float) (iz + zw);
                scratch[o++] = base[i + 3];
                scratch[o++] = base[i + 4];
                scratch[o++] = base[i + 5];
                scratch[o++] = light[0];
                scratch[o++] = light[1];
            }
        }

        glBindTexture(GL_TEXTURE_2D, texture);
        draw(scratch, floats);
    }

    /** Head free; arms reach forward (classic undead); legs scissor. */
    private void poseHumanoid(Part[] model, Mob mob, float legSwing, boolean armsForward) {
        Part rArm = model[2];
        Part lArm = model[3];
        if (armsForward) {
            float bob = (float) Math.sin(mob.limbSwing * 0.5f) * 0.06f * mob.limbSwingAmount;
            rArm.rotX = (float) (Math.PI / 2) + bob;
            lArm.rotX = (float) (Math.PI / 2) - bob;
        } else {
            rArm.rotX = legSwing * 0.8f;
            lArm.rotX = -legSwing * 0.8f;
        }
        rArm.rotY = 0;
        lArm.rotY = 0;
        model[4].rotX = legSwing;
        model[5].rotX = -legSwing;
        model[4].rotY = 0;
        model[5].rotY = 0;
        model[1].rotX = 0;
        model[1].rotY = 0;
    }

    /** Two legs scissor; wings flap (roll about Z) with the walk cycle. */
    private void poseChicken(Part[] model, Mob mob, float legSwing) {
        model[1].rotX = 0;
        model[1].rotY = 0;
        model[2].rotX = legSwing;
        model[3].rotX = -legSwing;
        model[2].rotY = 0;
        model[3].rotY = 0;
        float flap = 0.3f + (float) Math.sin(mob.limbSwing) * 0.4f * mob.limbSwingAmount;
        model[4].rotZ = flap;
        model[5].rotZ = -flap;
        for (int i = 4; i < 6; i++) {
            model[i].rotX = 0;
            model[i].rotY = 0;
        }
    }

    /** Eight legs droop outward (roll about Z) and fan front-to-back. */
    private void poseSpider(Part[] model, Mob mob) {
        model[1].rotX = 0;
        model[1].rotY = 0;
        float swing = (float) Math.cos(mob.limbSwing * 0.6f) * 0.25f * mob.limbSwingAmount;
        float[] fan = {0.55f, 0.2f, -0.2f, -0.55f};
        for (int i = 0; i < 4; i++) {
            float walk = (i % 2 == 0 ? swing : -swing);
            Part right = model[2 + i];
            right.rotZ = -0.45f;
            right.rotY = fan[i] + walk;
            right.rotX = 0;
            Part left = model[6 + i];
            left.rotZ = -0.45f;
            left.rotY = (float) Math.PI - fan[i] + walk;
            left.rotX = 0;
        }
    }

    /** Diagonal leg pairs swing in opposite phase. */
    private void poseQuadruped(Part[] model, Mob mob, float legSwing) {
        model[1].rotX = 0;
        model[1].rotY = 0;
        model[2].rotX = legSwing;
        model[3].rotX = -legSwing;
        model[4].rotX = -legSwing;
        model[5].rotX = legSwing;
        for (int i = 2; i < 6; i++) {
            model[i].rotY = 0;
        }
    }

    /** Draws another player's avatar with the modern model and their skin. */
    private void renderRemotePlayer(Shader shader, World world, RemotePlayer remote, float partialTick) {
        float bodyYaw = MathUtil.lerpAngle(remote.prevYaw, remote.yaw, partialTick);
        float headYaw = MathUtil.lerpAngle(remote.prevHeadYaw, remote.headYaw, partialTick);
        double ix = MathUtil.lerp(remote.prevX, remote.x, partialTick);
        double iy = MathUtil.lerp(remote.prevY, remote.y, partialTick);
        double iz = MathUtil.lerp(remote.prevZ, remote.z, partialTick);
        sampleLight(world, ix, iy + remote.height * 0.5, iz, light);
        int tex = resolveSkin(remote.name, remote.skinPixels, remote.skinVersion);
        float hurtMix = (remote.hurtTime > 0 || remote.deathTime > 0) ? 1f : 0f;
        renderPlayer(shader, tex, remote.slimModel, ix, iy, iz, bodyYaw, headYaw, remote.headPitch,
                remote.limbSwing, remote.limbSwingAmount, false, false, 0f, 0f, hurtMix,
                light[0], light[1]);
    }

    /**
     * Draws the local player's own avatar (third-person view). Binds the model
     * VAO itself since it runs outside the {@link #render} mob loop.
     */
    public void renderLocalPlayer(Shader shader, World world, com.minecraft.entity.Player player,
                                  float partialTick, float armSwing) {
        glBindVertexArray(vao);
        double ix = MathUtil.lerp(player.prevX, player.x, partialTick);
        double iy = MathUtil.lerp(player.prevY, player.y, partialTick);
        double iz = MathUtil.lerp(player.prevZ, player.z, partialTick);
        sampleLight(world, ix, iy + player.height * 0.5, iz, light);
        int tex = resolveSkin("local", player.skinPixels, player.skinVersion);
        // Subtle idle bob when standing still (amplitude 0.05, period ~2s).
        float bobAngle = (float) (((world.time() % 40) + partialTick) / 40f * Math.PI * 2);
        float idleBob = (float) Math.sin(bobAngle) * 0.05f * (1f - player.limbSwingAmount);
        float hurtMix = player.hurtTime > 0 ? 1f : 0f;
        renderPlayer(shader, tex, player.slimModel, ix, iy, iz,
                player.yaw, player.yaw, player.pitch,
                player.limbSwing, player.limbSwingAmount, player.sneaking, player.sprinting,
                armSwing, idleBob, hurtMix, light[0], light[1]);
        glBindVertexArray(0);
    }

    /**
     * Draws a single, fully-lit player model at the origin facing {@code yaw},
     * for the skin editor's rotating preview. Binds the model VAO itself.
     */
    public void renderPlayerPreview(Shader shader, int skinTex, boolean slim, float yaw) {
        glBindVertexArray(vao);
        renderPlayer(shader, skinTex, slim, 0, 0, 0, yaw, yaw, 0f,
                0f, 0f, false, false, 0f, 0f, 0f, 1f, 1f);
        glBindVertexArray(0);
    }

    /**
     * Poses and streams a player model at a world position. The VAO must already
     * be bound. {@code skyLight}/{@code blockLight} are 0..1 (use 1,1 for an
     * unlit preview). Used for remote players, the local third-person avatar, and
     * the skin editor preview.
     */
    public void renderPlayer(Shader shader, int skinTex, boolean slim,
                             double ix, double iy, double iz,
                             float bodyYaw, float headYaw, float headPitch,
                             float limbSwing, float limbSwingAmount,
                             boolean sneaking, boolean sprinting, float armSwing,
                             float idleBob, float hurtMix, float skyLight, float blockLight) {
        Part[] model = slim ? playerModelSlim : playerModel;
        float legSwing = (float) Math.sin(limbSwing) * 0.8f * limbSwingAmount;
        posePlayer(model, legSwing, sneaking, sprinting, armSwing, headYaw, bodyYaw, headPitch);
        if (hurtMix > 0f) {
            shader.setVec4("uTint", 1f, 0.4f, 0.4f, 0);
        } else {
            shader.setVec4("uTint", 1, 1, 1, 0);
        }
        light[0] = skyLight;
        light[1] = blockLight;
        streamModel(model, ix, iy + idleBob, iz, bodyYaw, skinTex);
        shader.setVec4("uTint", 1, 1, 1, 0);
    }

    /** Walk swing on limbs, attack swing and crouch lean on the right-hand arm. */
    private void posePlayer(Part[] model, float legSwing, boolean sneaking, boolean sprinting,
                            float armSwing, float headYaw, float bodyYaw, float headPitch) {
        Part head = model[0];
        Part body = model[1];
        Part rArm = model[2];
        Part lArm = model[3];
        Part rLeg = model[4];
        Part lLeg = model[5];
        Part hat = model[6];
        float lean = sneaking ? (float) Math.toRadians(40)
                : (sprinting ? (float) Math.toRadians(5) : 0f);
        // Attack swing on the right arm: 0 -> -90deg -> 0 across the arc.
        float swingArc = -(float) Math.sin(armSwing * Math.PI) * (float) (Math.PI / 2);
        rArm.rotX = -legSwing + swingArc + lean;
        rArm.rotY = 0;
        rArm.rotZ = 0;
        lArm.rotX = legSwing + lean;
        lArm.rotY = 0;
        lArm.rotZ = 0;
        rLeg.rotX = legSwing;
        rLeg.rotY = 0;
        rLeg.rotZ = 0;
        lLeg.rotX = -legSwing;
        lLeg.rotY = 0;
        lLeg.rotZ = 0;
        body.rotX = lean;
        body.rotY = 0;
        body.rotZ = 0;
        float relHeadYaw = -MathUtil.wrapAngle(headYaw - bodyYaw);
        float headTilt = -headPitch + lean;
        head.rotX = headTilt;
        head.rotY = relHeadYaw;
        head.rotZ = 0;
        hat.rotX = headTilt;
        hat.rotY = relHeadYaw;
        hat.rotZ = 0;
    }

    /** Streams a posed model (pivot rotate, body yaw, translate) to the VBO. */
    private void streamModel(Part[] model, double ix, double iy, double iz, float bodyYaw, int tex) {
        int floats = model.length * 36 * FLOATS_PER_VERTEX;
        if (scratch.length < floats) {
            scratch = new float[floats];
        }
        int o = 0;
        float cosYaw = (float) Math.cos(-bodyYaw);
        float sinYaw = (float) Math.sin(-bodyYaw);
        for (Part part : model) {
            float cx = (float) Math.cos(part.rotX);
            float sx = (float) Math.sin(part.rotX);
            float cy = (float) Math.cos(part.rotY);
            float sy = (float) Math.sin(part.rotY);
            float cz = (float) Math.cos(part.rotZ);
            float sz = (float) Math.sin(part.rotZ);
            float[] base = part.base;
            for (int i = 0; i < base.length; i += BASE_FLOATS) {
                float x = base[i];
                float y = base[i + 1];
                float z = base[i + 2];
                float yp = cx * y - sx * z;
                float z1 = sx * y + cx * z;
                float x0 = cz * x - sz * yp;
                float y1 = sz * x + cz * yp;
                float x1 = cy * x0 + sy * z1;
                float z2 = -sy * x0 + cy * z1;
                x1 += part.pivotX;
                y1 += part.pivotY;
                float z3 = z2 + part.pivotZ;
                float xw = cosYaw * x1 + sinYaw * z3;
                float zw = -sinYaw * x1 + cosYaw * z3;
                scratch[o++] = (float) (ix + xw);
                scratch[o++] = (float) (iy + y1);
                scratch[o++] = (float) (iz + zw);
                scratch[o++] = base[i + 3];
                scratch[o++] = base[i + 4];
                scratch[o++] = base[i + 5];
                scratch[o++] = light[0];
                scratch[o++] = light[1];
            }
        }
        glBindTexture(GL_TEXTURE_2D, tex);
        draw(scratch, floats);
    }

    private void renderArrow(World world, Arrow arrow, float partialTick) {
        double ix = MathUtil.lerp(arrow.prevX, arrow.x, partialTick);
        double iy = MathUtil.lerp(arrow.prevY, arrow.y, partialTick);
        double iz = MathUtil.lerp(arrow.prevZ, arrow.z, partialTick);
        sampleLight(world, ix, iy, iz, light);
        float cosPitch = (float) Math.cos(-arrow.pitch);
        float sinPitch = (float) Math.sin(-arrow.pitch);
        float cosYaw = (float) Math.cos(-arrow.yaw);
        float sinYaw = (float) Math.sin(-arrow.yaw);

        int floats = arrowModel.length / BASE_FLOATS * FLOATS_PER_VERTEX;
        if (scratch.length < floats) {
            scratch = new float[floats];
        }
        int o = 0;
        for (int i = 0; i < arrowModel.length; i += BASE_FLOATS) {
            float x = arrowModel[i];
            float y = arrowModel[i + 1];
            float z = arrowModel[i + 2];
            float y1 = cosPitch * y - sinPitch * z;
            float z1 = sinPitch * y + cosPitch * z;
            float x1 = cosYaw * x + sinYaw * z1;
            float z2 = -sinYaw * x + cosYaw * z1;
            scratch[o++] = (float) (ix + x1);
            scratch[o++] = (float) (iy + y1);
            scratch[o++] = (float) (iz + z2);
            scratch[o++] = arrowModel[i + 3];
            scratch[o++] = arrowModel[i + 4];
            scratch[o++] = arrowModel[i + 5];
            scratch[o++] = light[0];
            scratch[o++] = light[1];
        }
        draw(scratch, floats);
    }

    private void draw(float[] verts, int floatCount) {
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        FloatBuffer buffer = MemoryUtil.memAllocFloat(floatCount);
        buffer.put(verts, 0, floatCount).flip();
        glBufferData(GL_ARRAY_BUFFER, buffer, GL_DYNAMIC_DRAW);
        MemoryUtil.memFree(buffer);
        glDrawArrays(GL_TRIANGLES, 0, floatCount / FLOATS_PER_VERTEX);
    }

    public void dispose() {
        glDeleteVertexArrays(vao);
        glDeleteBuffers(vbo);
        glDeleteTextures(zombieTex);
        glDeleteTextures(defaultPlayerTex);
        for (CachedSkin cached : skinCache.values()) {
            glDeleteTextures(cached.tex);
        }
        skinCache.clear();
        glDeleteTextures(skeletonTex);
        glDeleteTextures(creeperTex);
        glDeleteTextures(pigTex);
        glDeleteTextures(pigmanTex);
        glDeleteTextures(cowTex);
        glDeleteTextures(sheepTex);
        glDeleteTextures(chickenTex);
        glDeleteTextures(spiderTex);
        glDeleteTextures(slimeTex);
        glDeleteTextures(arrowTex);
        glDeleteTextures(villagerTex);
        glDeleteTextures(golemTex);
        glDeleteTextures(pillagerTex);
        glDeleteTextures(vindicatorTex);
        glDeleteTextures(zombieVillagerTex);
    }
}
