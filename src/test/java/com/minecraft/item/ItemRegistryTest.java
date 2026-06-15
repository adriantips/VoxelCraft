package com.minecraft.item;

import com.minecraft.world.BlockRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemRegistryTest {

    @Test
    void resolvesBlocksAndItemsByName() {
        assertEquals(BlockRegistry.STONE, ItemRegistry.idByName("stone"));
        assertEquals(BlockRegistry.STONE, ItemRegistry.idByName("Stone"));
        assertEquals(BlockRegistry.COMMAND_BLOCK, ItemRegistry.idByName("command_block"));
        assertEquals(BlockRegistry.COMMAND_BLOCK, ItemRegistry.idByName("command block"));
        assertEquals(ItemRegistry.DIAMOND, ItemRegistry.idByName("Diamond"));
    }

    @Test
    void resolvesNumericIds() {
        assertEquals(BlockRegistry.STONE, ItemRegistry.idByName("1"));
        assertEquals(ItemRegistry.DIAMOND, ItemRegistry.idByName(String.valueOf(ItemRegistry.DIAMOND)));
    }

    @Test
    void rejectsUnknownAndAir() {
        assertEquals(-1, ItemRegistry.idByName("notathing"));
        assertEquals(-1, ItemRegistry.idByName("0"));
        assertEquals(-1, ItemRegistry.idByName(""));
    }

    @Test
    void taggedStacksDoNotMerge() {
        ItemStack a = new ItemStack(BlockRegistry.COMMAND_BLOCK, 1);
        ItemStack b = new ItemStack(BlockRegistry.COMMAND_BLOCK, 1);
        assertTrue(a.canStackWith(b));
        a.setTag("gamemode creative");
        assertTrue(!a.canStackWith(b), "a tagged stack never merges");
        assertEquals("gamemode creative", a.copy().tag(), "copy preserves the tag");
        assertEquals("gamemode creative", a.split(1).tag(), "split preserves the tag");
    }
}
