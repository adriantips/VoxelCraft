package com.minecraft.texture;

import com.minecraft.texture.generated.MobSkins;
import com.minecraft.texture.generated.TileTextures;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Procedural texture generation runs without GL. Exercises every painter
 * (including the new village/trade tiles) to catch out-of-bounds writes and
 * sizing mistakes that would otherwise only surface at runtime.
 */
class TextureBuildTest {

    @Test
    void atlasBuildsAtCorrectSize() {
        BufferedImage atlas = TileTextures.buildAtlas();
        assertNotNull(atlas);
        assertEquals(TextureAtlas.ATLAS_SIZE, atlas.getWidth());
        assertEquals(TextureAtlas.ATLAS_SIZE, atlas.getHeight());
    }

    @Test
    void villageTilesAreNotBlank() {
        BufferedImage atlas = TileTextures.buildAtlas();
        // A handful of the new tiles should have painted at least one pixel.
        assertTrue(tileHasPixels(atlas, TextureAtlas.TILE_SANDSTONE_TOP));
        assertTrue(tileHasPixels(atlas, TextureAtlas.TILE_CHEST_FRONT));
        assertTrue(tileHasPixels(atlas, TextureAtlas.TILE_EMERALD));
        assertTrue(tileHasPixels(atlas, TextureAtlas.TILE_PUMPKIN_FACE));
        assertTrue(tileHasPixels(atlas, TextureAtlas.TILE_IRON_BLOCK));
    }

    @Test
    void armorTilesAreNotBlank() {
        BufferedImage atlas = TileTextures.buildAtlas();
        for (com.minecraft.item.ArmorMaterial material : com.minecraft.item.ArmorMaterial.values()) {
            for (com.minecraft.item.ArmorType type : com.minecraft.item.ArmorType.values()) {
                assertTrue(tileHasPixels(atlas, TextureAtlas.tileForArmor(material, type)),
                        material + " " + type + " sprite should be painted");
            }
        }
    }

    @Test
    void newMobSkinsBuild() {
        for (BufferedImage skin : new BufferedImage[]{
                MobSkins.villager(), MobSkins.ironGolem(), MobSkins.pillager(),
                MobSkins.vindicator(), MobSkins.zombieVillager()}) {
            assertNotNull(skin);
            assertEquals(MobSkins.SIZE, skin.getWidth());
            assertEquals(MobSkins.SIZE, skin.getHeight());
        }
    }

    private static boolean tileHasPixels(BufferedImage atlas, int tile) {
        int tx = (tile % TextureAtlas.TILES_PER_ROW) * TextureAtlas.TILE_SIZE;
        int ty = (tile / TextureAtlas.TILES_PER_ROW) * TextureAtlas.TILE_SIZE;
        for (int y = 0; y < TextureAtlas.TILE_SIZE; y++) {
            for (int x = 0; x < TextureAtlas.TILE_SIZE; x++) {
                if ((atlas.getRGB(tx + x, ty + y) >>> 24) != 0) {
                    return true;
                }
            }
        }
        return false;
    }
}
