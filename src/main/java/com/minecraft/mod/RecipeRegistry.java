package com.minecraft.mod;

import com.minecraft.item.Item;
import com.minecraft.item.ItemStack;

import java.util.List;
import java.util.Map;

/**
 * Mod-facing recipe registry, adding to the game's crafting and smelting tables.
 */
public interface RecipeRegistry {

    /**
     * Adds a shaped crafting recipe. Rows of the {@code pattern} are separated
     * by newlines (or '/'); each non-space character maps through {@code key} to
     * an item or block. Example:
     * <pre>addShaped("RR\nRR", Map.of('R', ruby), new ItemStack(rubyBlock.id, 1));</pre>
     */
    void addShaped(String pattern, Map<Character, Item> key, ItemStack output);

    /** Adds a shapeless crafting recipe from an unordered ingredient list. */
    void addShapeless(List<Item> inputs, ItemStack output);

    /** Adds a furnace smelting recipe producing {@code output} after {@code ticks}. */
    void addSmelting(Item input, ItemStack output, int ticks);
}
