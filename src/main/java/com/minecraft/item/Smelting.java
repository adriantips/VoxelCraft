package com.minecraft.item;

import com.minecraft.world.BlockRegistry;

import java.util.HashMap;
import java.util.Map;

/**
 * Furnace smelting recipes and fuel burn times, with Beta 1.7.3 values:
 * one item smelts in 200 ticks (10 seconds), coal burns for 1600 (8 items).
 */
public final class Smelting {

    /** Ticks to smelt one item. */
    public static final int SMELT_TICKS = 200;

    private static final Map<Integer, Integer> RESULTS = new HashMap<>();
    private static final Map<Integer, Integer> FUEL_TICKS = new HashMap<>();

    static {
        RESULTS.put(BlockRegistry.IRON_ORE, ItemRegistry.IRON_INGOT);
        RESULTS.put(BlockRegistry.GOLD_ORE, ItemRegistry.GOLD_INGOT);
        RESULTS.put(BlockRegistry.SAND, BlockRegistry.GLASS);
        RESULTS.put(BlockRegistry.COBBLESTONE, BlockRegistry.STONE);
        // Cooking raw foods into their edible variants.
        RESULTS.put(ItemRegistry.RAW_BEEF, ItemRegistry.COOKED_BEEF);
        RESULTS.put(ItemRegistry.RAW_PORKCHOP, ItemRegistry.COOKED_PORKCHOP);
        RESULTS.put(ItemRegistry.RAW_CHICKEN, ItemRegistry.COOKED_CHICKEN);
        RESULTS.put(ItemRegistry.RAW_MUTTON, ItemRegistry.COOKED_MUTTON);
        RESULTS.put(ItemRegistry.RAW_COD, ItemRegistry.COOKED_COD);
        RESULTS.put(ItemRegistry.RAW_SALMON, ItemRegistry.COOKED_SALMON);

        FUEL_TICKS.put(ItemRegistry.COAL, 1600);
        FUEL_TICKS.put(BlockRegistry.PLANKS, 300);
        FUEL_TICKS.put(BlockRegistry.LOG, 300);
        FUEL_TICKS.put(BlockRegistry.CRAFTING_TABLE, 300);
        FUEL_TICKS.put(ItemRegistry.STICK, 100);
        FUEL_TICKS.put(ItemRegistry.WOODEN_PICKAXE, 200);
        FUEL_TICKS.put(ItemRegistry.WOODEN_AXE, 200);
        FUEL_TICKS.put(ItemRegistry.WOODEN_SHOVEL, 200);
        FUEL_TICKS.put(ItemRegistry.WOODEN_SWORD, 200);
        FUEL_TICKS.put(ItemRegistry.WOODEN_HOE, 200);
    }

    /** Per-input smelt-time overrides registered by mods; default is SMELT_TICKS. */
    private static final Map<Integer, Integer> TICKS = new HashMap<>();
    private static final java.util.Set<Integer> MOD_INPUTS = new java.util.LinkedHashSet<>();

    private Smelting() {
    }

    /** The item id this input smelts into, or 0 when it is not smeltable. */
    public static int result(int id) {
        return RESULTS.getOrDefault(id, 0);
    }

    /** Smelt duration in ticks for an input, defaulting to {@link #SMELT_TICKS}. */
    public static int ticksFor(int input) {
        return TICKS.getOrDefault(input, SMELT_TICKS);
    }

    // ---- Mod registration ----------------------------------------------------

    /** Adds or overrides a smelting recipe (used by the mod recipe registry). */
    public static void addRecipe(int input, int output, int ticks) {
        RESULTS.put(input, output);
        if (ticks > 0) {
            TICKS.put(input, ticks);
        }
        MOD_INPUTS.add(input);
    }

    /** Removes every mod smelting recipe (used by hot reload). */
    public static void clearDynamic() {
        for (int input : MOD_INPUTS) {
            RESULTS.remove(input);
            TICKS.remove(input);
        }
        MOD_INPUTS.clear();
    }

    /** Burn duration in ticks, or 0 when the item is not a fuel. */
    public static int fuelTicks(int id) {
        return FUEL_TICKS.getOrDefault(id, 0);
    }
}
