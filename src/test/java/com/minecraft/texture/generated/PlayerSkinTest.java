package com.minecraft.texture.generated;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** The procedural default skin: deterministic, 64x64, modern UV layout. */
class PlayerSkinTest {

    private static int alpha(int[] px, int x, int y) {
        return (px[y * PlayerSkin.SIZE + x] >>> 24) & 0xFF;
    }

    @Test
    void defaultIsDeterministicAnd64x64() {
        int[] a = PlayerSkin.defaultPixels();
        int[] b = PlayerSkin.defaultPixels();
        assertEquals(64 * 64, a.length);
        assertArrayEquals(a, b, "the default skin must be deterministic");
    }

    @Test
    void bodyIsOpaqueAndHatLayerIsTransparent() {
        int[] px = PlayerSkin.defaultPixels();
        // Head front face centre (skin layout: front at x=8,y=8) is painted.
        assertEquals(0xFF, alpha(px, 12, 12), "the head front face is opaque");
        // Body front face centre (16,16 -> front at 20,20) is painted.
        assertEquals(0xFF, alpha(px, 24, 24), "the body front face is opaque");
        // The hat overlay region (32,0) is left fully transparent by default.
        assertEquals(0, alpha(px, 40, 4), "the hat layer is transparent by default");
    }
}
