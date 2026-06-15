package com.minecraft.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnvilTest {

    private static ItemStack enchanted(int id, Enchantment e, int level) {
        ItemStack stack = new ItemStack(id, 1);
        Enchantments.apply(stack, e, level);
        return stack;
    }

    @Test
    void applyBookTransfersEnchantAndCostsItsLevels() {
        ItemStack sword = new ItemStack(ItemRegistry.DIAMOND_SWORD, 1);
        ItemStack book = enchanted(ItemRegistry.ENCHANTED_BOOK, Enchantment.SHARPNESS, 3);

        Anvil.Result result = Anvil.combine(sword, book, "");
        assertNotNull(result);
        assertEquals(3, Enchantments.level(result.output(), Enchantment.SHARPNESS));
        assertEquals(3, result.xpCost());
        // Inputs untouched.
        assertEquals(0, Enchantments.level(sword, Enchantment.SHARPNESS));
    }

    @Test
    void combineSameTypeKeepsHigherLevel() {
        ItemStack a = enchanted(ItemRegistry.DIAMOND_SWORD, Enchantment.SHARPNESS, 2);
        ItemStack b = enchanted(ItemRegistry.DIAMOND_SWORD, Enchantment.SHARPNESS, 4);

        Anvil.Result result = Anvil.combine(a, b, "");
        assertNotNull(result);
        assertEquals(4, Enchantments.level(result.output(), Enchantment.SHARPNESS));
        assertEquals(4, result.xpCost()); // sacrifice level sum
    }

    @Test
    void renameOnlyCostsOneLevel() {
        ItemStack pick = new ItemStack(ItemRegistry.IRON_PICKAXE, 1);
        Anvil.Result result = Anvil.combine(pick, ItemStack.empty(), "Diggy");
        assertNotNull(result);
        assertEquals("Diggy", Enchantments.customName(result.output()));
        assertEquals(1, result.xpCost());
    }

    @Test
    void mergeAndRenameCombineCosts() {
        ItemStack a = enchanted(ItemRegistry.DIAMOND_SWORD, Enchantment.SHARPNESS, 1);
        ItemStack b = enchanted(ItemRegistry.DIAMOND_SWORD, Enchantment.SHARPNESS, 3);
        Anvil.Result result = Anvil.combine(a, b, "Stabby");
        assertNotNull(result);
        assertEquals(3, Enchantments.level(result.output(), Enchantment.SHARPNESS));
        assertEquals("Stabby", Enchantments.customName(result.output()));
        assertEquals(4, result.xpCost()); // 3 (sacrifice) + 1 (rename)
    }

    @Test
    void noChangeReturnsNull() {
        ItemStack plain = new ItemStack(ItemRegistry.IRON_PICKAXE, 1);
        assertNull(Anvil.combine(plain, ItemStack.empty(), ""));
        assertNull(Anvil.combine(ItemStack.empty(), ItemStack.empty(), "x"));
    }

    @Test
    void mismatchedItemTypesAreInvalid() {
        ItemStack sword = new ItemStack(ItemRegistry.DIAMOND_SWORD, 1);
        ItemStack pick = enchanted(ItemRegistry.IRON_PICKAXE, Enchantment.EFFICIENCY, 2);
        assertNull(Anvil.combine(sword, pick, ""));
    }

    @Test
    void bookEnchantWrongForItemDoesNotApply() {
        // Efficiency cannot sit on a sword: nothing transfers, so no operation.
        ItemStack sword = new ItemStack(ItemRegistry.DIAMOND_SWORD, 1);
        ItemStack book = enchanted(ItemRegistry.ENCHANTED_BOOK, Enchantment.EFFICIENCY, 3);
        assertNull(Anvil.combine(sword, book, ""));
    }

    @Test
    void mergeNeverExceedsMaxLevel() {
        ItemStack a = enchanted(ItemRegistry.DIAMOND_SWORD, Enchantment.SHARPNESS, 2);
        ItemStack b = enchanted(ItemRegistry.DIAMOND_SWORD, Enchantment.SHARPNESS, 5);
        Anvil.Result result = Anvil.combine(a, b, "");
        assertNotNull(result);
        int merged = Enchantments.level(result.output(), Enchantment.SHARPNESS);
        assertEquals(5, merged);
        assertTrue(merged <= Enchantment.SHARPNESS.maxLevel);
    }
}
