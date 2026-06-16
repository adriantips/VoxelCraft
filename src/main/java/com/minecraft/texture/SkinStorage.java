package com.minecraft.texture;

import com.minecraft.texture.generated.PlayerSkin;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;

/**
 * Reads and writes 64x64 ARGB player skins as standard PNGs via {@link ImageIO}
 * (no external libraries). Skins live in a {@code skins/} folder next to the
 * jar, one file per username; the same encode/decode helpers serialize a skin
 * for the network. Anything that is not exactly 64x64 is rejected so a bad file
 * can never corrupt the model's UV reads.
 */
public final class SkinStorage {

    public static final int SIZE = PlayerSkin.SIZE;
    /** Folder holding per-player skins, created on first save. */
    private static final File DIR = new File("skins");

    private SkinStorage() {
    }

    /** Skin file for a username, e.g. {@code skins/Steve.png}. */
    public static File fileFor(String username) {
        return new File(DIR, sanitize(username) + ".png");
    }

    /** Strips path-unsafe characters so a username maps to one plain filename. */
    public static String sanitize(String username) {
        String cleaned = username == null ? "" : username.replaceAll("[^A-Za-z0-9_.-]", "_");
        return cleaned.isEmpty() ? "player" : cleaned;
    }

    /**
     * Loads {@code skins/<username>.png} if present and valid; otherwise returns
     * a fresh copy of the procedural default so callers always get a usable skin.
     */
    public static int[] loadOrDefault(String username) {
        int[] pixels = loadFile(fileFor(username));
        return pixels != null ? pixels : PlayerSkin.defaultPixels();
    }

    /** Writes a skin to {@code skins/<username>.png}; returns false on failure. */
    public static boolean save(String username, int[] pixels) {
        return writeFile(fileFor(username), pixels);
    }

    /** Reads a PNG file into 64x64 ARGB pixels, or null if missing/invalid. */
    public static int[] loadFile(File file) {
        if (file == null || !file.isFile()) {
            return null;
        }
        try {
            return toPixels(ImageIO.read(file));
        } catch (IOException e) {
            return null;
        }
    }

    /** Writes 64x64 ARGB pixels to an arbitrary PNG file (export). */
    public static boolean writeFile(File file, int[] pixels) {
        if (file == null || pixels == null || pixels.length != SIZE * SIZE) {
            return false;
        }
        File parent = file.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        try {
            ImageIO.write(toImage(pixels), "png", file);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Encodes 64x64 ARGB pixels to PNG bytes (for the network). */
    public static byte[] encode(int[] pixels) {
        if (pixels == null || pixels.length != SIZE * SIZE) {
            return new byte[0];
        }
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(toImage(pixels), "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            return new byte[0];
        }
    }

    /** Decodes PNG bytes back to 64x64 ARGB pixels, or null if not 64x64. */
    public static int[] decode(byte[] pngBytes) {
        if (pngBytes == null || pngBytes.length == 0) {
            return null;
        }
        try {
            return toPixels(ImageIO.read(new ByteArrayInputStream(pngBytes)));
        } catch (IOException e) {
            return null;
        }
    }

    private static int[] toPixels(BufferedImage image) {
        if (image == null || image.getWidth() != SIZE || image.getHeight() != SIZE) {
            return null;
        }
        return image.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
    }

    private static BufferedImage toImage(int[] pixels) {
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, SIZE, SIZE, pixels, 0, SIZE);
        return image;
    }
}
