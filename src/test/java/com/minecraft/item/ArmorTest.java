package com.minecraft.item;

import com.minecraft.entity.Player;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArmorTest {

    private World worldWithFloor() {
        World world = new World(0L);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                world.setBlock(x, 10, z, BlockRegistry.STONE);
            }
        }
        return world;
    }

    private Player groundedPlayer() {
        World world = worldWithFloor();
        Player player = new Player(world);
        player.setPosition(0.5, 11, 0.5);
        return player;
    }

    @Test
    void everyTierRegistersFourTypedPieces() {
        for (ArmorMaterial material : ArmorMaterial.values()) {
            for (ArmorType type : ArmorType.values()) {
                Item item = ItemRegistry.get(material.id(type));
                assertNotNull(item, material + " " + type + " should be registered");
                assertTrue(item.isArmor());
                assertEquals(material, item.armorMaterial);
                assertEquals(type, item.armorType);
                assertEquals(1, item.maxStack, "armor never stacks");
            }
        }
    }

    @Test
    void legacyIdsStillResolveToTheirVanillaPieces() {
        assertEquals(ArmorMaterial.IRON.id(ArmorType.HELMET), ItemRegistry.IRON_HELMET);
        assertEquals(ArmorMaterial.IRON.id(ArmorType.BOOTS), ItemRegistry.IRON_BOOTS);
        assertEquals(ArmorMaterial.DIAMOND.id(ArmorType.CHESTPLATE), ItemRegistry.DIAMOND_CHESTPLATE);
        assertEquals("Iron Helmet", ItemRegistry.name(ItemRegistry.IRON_HELMET));
    }

    @Test
    void fullIronReducesIncomingDamage() {
        Player player = groundedPlayer();
        for (ArmorType type : ArmorType.values()) {
            player.inventory.setArmor(type.ordinal(),
                    new ItemStack(ArmorMaterial.IRON.id(type), 1));
        }
        assertEquals(15, player.armorPoints(), "iron set = 2+6+5+2 points");
        player.hurt(10); // 15 points -> 60% reduction -> ceil(10*0.4)=4
        assertEquals(16, player.health);
    }

    @Test
    void fullDiamondCapsAtEightyPercent() {
        Player player = groundedPlayer();
        for (ArmorType type : ArmorType.values()) {
            player.inventory.setArmor(type.ordinal(),
                    new ItemStack(ArmorMaterial.DIAMOND.id(type), 1));
        }
        assertEquals(20, player.armorPoints());
        player.hurt(10); // 80% reduction -> ceil(10*0.2)=2
        assertEquals(18, player.health);
    }

    @Test
    void noArmorTakesFullDamage() {
        Player player = groundedPlayer();
        player.hurt(6);
        assertEquals(14, player.health);
    }

    @Test
    void armorWearsDownAndBreaks() {
        Player player = groundedPlayer();
        // Wood boots: factor 3 * piece 13 = 39 durability.
        player.inventory.setArmor(ArmorType.BOOTS.ordinal(),
                new ItemStack(ArmorMaterial.WOOD.id(ArmorType.BOOTS), 1));
        player.inventory.damageArmor(100);
        assertTrue(player.inventory.getArmor(ArmorType.BOOTS.ordinal()).isEmpty(),
                "armor breaks once durability is exhausted");
    }

    @Test
    void helmetAndBootsCraftFromIngredient() {
        // Helmet: MMM / M M (top-left of a 3x3 table grid).
        int iron = ItemRegistry.IRON_INGOT;
        int[] helmetGrid = {
                iron, iron, iron,
                iron, 0, iron,
                0, 0, 0,
        };
        CraftingManager.Result helmet = CraftingManager.match(helmetGrid, 3);
        assertNotNull(helmet);
        assertEquals(ArmorMaterial.IRON.id(ArmorType.HELMET), helmet.id());

        // Boots: M M / M M.
        int[] bootsGrid = {
                iron, 0, iron,
                iron, 0, iron,
                0, 0, 0,
        };
        CraftingManager.Result boots = CraftingManager.match(bootsGrid, 3);
        assertNotNull(boots);
        assertEquals(ArmorMaterial.IRON.id(ArmorType.BOOTS), boots.id());
    }
}
