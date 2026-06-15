package com.minecraft.entity;

import com.minecraft.client.CreativeInventory;
import com.minecraft.item.ItemStack;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerCreativeTest {

    private World floorWorld(int floorY) {
        World world = new World(0L);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                world.setBlock(x, floorY, z, BlockRegistry.STONE);
            }
        }
        return world;
    }

    @Test
    void gameModeParsesAliases() {
        assertEquals(GameMode.CREATIVE, GameMode.parse("creative"));
        assertEquals(GameMode.CREATIVE, GameMode.parse("C"));
        assertEquals(GameMode.CREATIVE, GameMode.parse("1"));
        assertEquals(GameMode.SURVIVAL, GameMode.parse("survival"));
        assertEquals(GameMode.SURVIVAL, GameMode.parse("0"));
        assertEquals(null, GameMode.parse("nonsense"));
    }

    @Test
    void creativePlayerIsInvincible() {
        Player player = new Player(floorWorld(10));
        player.setGameMode(GameMode.CREATIVE);
        assertFalse(player.hurt(5));
        assertEquals(player.maxHealth, player.health);
    }

    @Test
    void switchingModesKeepsInventory() {
        Player player = new Player(floorWorld(10));
        player.inventory.set(0, new ItemStack(BlockRegistry.STONE, 10));

        // The inventory is shared across modes (like vanilla): items grabbed in
        // creative carry over to survival and vice-versa.
        player.setGameMode(GameMode.CREATIVE);
        assertEquals(BlockRegistry.STONE, player.inventory.get(0).id());
        assertEquals(10, player.inventory.get(0).count());
        player.inventory.set(1, new ItemStack(BlockRegistry.GLOWSTONE, 64));

        player.setGameMode(GameMode.SURVIVAL);
        assertEquals(BlockRegistry.STONE, player.inventory.get(0).id());
        assertEquals(BlockRegistry.GLOWSTONE, player.inventory.get(1).id());
        assertEquals(64, player.inventory.get(1).count());
    }

    @Test
    void creativeFlightHasNoGravity() {
        Player player = new Player(floorWorld(10));
        player.setGameMode(GameMode.CREATIVE);
        player.flying = true;
        player.setPosition(0.5, 30, 0.5);
        for (int i = 0; i < 40; i++) {
            // No movement input, no ascend/descend: should hover, not fall.
            player.tick(0, 0, false, false, false);
        }
        assertTrue(player.flying, "flight should persist while airborne");
        assertEquals(30.0, player.y, 0.05, "no gravity should apply while flying");
    }

    @Test
    void searchFiltersByName() {
        int[] hits = CreativeInventory.search("diamond");
        assertTrue(hits.length > 0);
        for (int id : hits) {
            assertTrue(com.minecraft.item.ItemRegistry.name(id).toLowerCase().contains("diamond"));
        }
    }
}
