package com.minecraft.texture;

import com.minecraft.texture.generated.PlayerSkin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** PNG encode/decode, file round-trip and the strict 64x64 size guard. */
class SkinStorageTest {

    @Test
    void encodeDecodeRoundTripPreservesPixels() {
        int[] pixels = PlayerSkin.defaultPixels();
        byte[] bytes = SkinStorage.encode(pixels);
        assertTrue(bytes.length > 0 && bytes.length < 16 * 1024,
                "a 64x64 RGBA PNG is non-empty and well under the 16 KB cap");
        assertArrayEquals(pixels, SkinStorage.decode(bytes));
    }

    @Test
    void fileRoundTripPreservesPixels(@TempDir Path dir) {
        int[] pixels = PlayerSkin.defaultPixels();
        // Make a transparent pixel so alpha is exercised through PNG.
        pixels[10 * SkinStorage.SIZE + 10] = 0;
        File file = dir.resolve("Steve.png").toFile();
        assertTrue(SkinStorage.writeFile(file, pixels));
        assertArrayEquals(pixels, SkinStorage.loadFile(file));
    }

    @Test
    void decodeRejectsWrongSize() throws Exception {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        assertNull(SkinStorage.decode(out.toByteArray()), "a 32x32 PNG is not a valid skin");
        assertNull(SkinStorage.decode(new byte[0]));
        assertNull(SkinStorage.decode(null));
    }

    @Test
    void loadOrDefaultFallsBackWhenMissing() {
        int[] pixels = SkinStorage.loadOrDefault("no-such-user-xyz-" + System.nanoTime());
        assertNotNull(pixels);
        assertEquals(SkinStorage.SIZE * SkinStorage.SIZE, pixels.length);
    }

    @Test
    void sanitizeStripsPathCharacters() {
        assertEquals("a_b_c", SkinStorage.sanitize("a/b\\c"));
        assertEquals("player", SkinStorage.sanitize(""));
        assertEquals("player", SkinStorage.sanitize(null));
    }
}
