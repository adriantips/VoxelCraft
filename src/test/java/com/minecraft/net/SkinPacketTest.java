package com.minecraft.net;

import com.minecraft.texture.SkinStorage;
import com.minecraft.texture.generated.PlayerSkin;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Skin packet must frame and survive a round trip with its PNG bytes. */
class SkinPacketTest {

    private static Packet roundTrip(Packet packet) {
        byte[] bytes = Protocol.encode(packet);
        try {
            return Protocol.read(new DataInputStream(new ByteArrayInputStream(bytes)));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void skinRoundTripsIntact() {
        byte[] png = SkinStorage.encode(PlayerSkin.defaultPixels());
        assertTrue(png.length > 0);
        Packets.Skin decoded = assertInstanceOf(Packets.Skin.class,
                roundTrip(new Packets.Skin("Steve", true, png)));
        assertEquals("Steve", decoded.username());
        assertTrue(decoded.slimModel());
        assertArrayEquals(png, decoded.pngBytes());
    }

    @Test
    void emptySkinBytesRoundTrip() {
        Packets.Skin decoded = assertInstanceOf(Packets.Skin.class,
                roundTrip(new Packets.Skin("Alex", false, new byte[0])));
        assertEquals("Alex", decoded.username());
        assertEquals(0, decoded.pngBytes().length);
    }
}
