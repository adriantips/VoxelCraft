package com.minecraft.item;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps edible item ids to their {@link Food} nutrition. Kept separate from the
 * {@link ItemRegistry} so item construction stays simple; look up with
 * {@link #get(int)} (null when the item is not edible).
 */
public final class Foods {

    private static final Map<Integer, Food> FOODS = new HashMap<>();

    static {
        FOODS.put(ItemRegistry.COOKED_BEEF, new Food(8, 1.6f));
        FOODS.put(ItemRegistry.COOKED_PORKCHOP, new Food(8, 1.6f));
        FOODS.put(ItemRegistry.COOKED_CHICKEN, new Food(6, 1.2f));
        FOODS.put(ItemRegistry.COOKED_MUTTON, new Food(6, 1.6f));
        FOODS.put(ItemRegistry.ROTTEN_FLESH,
                new Food(4, 0.1f, false, Food.DEFAULT_EAT_TICKS, 0.8f, 30));
        FOODS.put(ItemRegistry.RAW_BEEF, new Food(3, 0.3f));
        FOODS.put(ItemRegistry.RAW_PORKCHOP, new Food(3, 0.3f));
        FOODS.put(ItemRegistry.RAW_CHICKEN,
                new Food(2, 0.2f, true, Food.DEFAULT_EAT_TICKS, 0.3f, 30));
        FOODS.put(ItemRegistry.RAW_MUTTON, new Food(2, 0.3f));
        FOODS.put(ItemRegistry.BREAD, new Food(5, 0.6f));
        FOODS.put(ItemRegistry.COOKED_COD, new Food(5, 1.2f));
        FOODS.put(ItemRegistry.COOKED_SALMON, new Food(6, 1.6f));
        FOODS.put(ItemRegistry.RAW_COD, new Food(2, 0.1f));
        FOODS.put(ItemRegistry.RAW_SALMON, new Food(2, 0.1f));
        // Village-traded foods.
        FOODS.put(ItemRegistry.APPLE, new Food(4, 0.3f));
        FOODS.put(ItemRegistry.CARROT, new Food(3, 0.6f));
        FOODS.put(ItemRegistry.POTATO, new Food(1, 0.3f));
        FOODS.put(ItemRegistry.COOKIE, new Food(2, 0.1f));
        FOODS.put(ItemRegistry.GOLDEN_APPLE, new Food(4, 1.2f));
    }

    private static final java.util.Set<Integer> MOD_IDS = new java.util.LinkedHashSet<>();

    private Foods() {
    }

    // ---- Mod registration ----------------------------------------------------

    /** Registers an edible mod item (used by the mod item registry). */
    public static void register(int id, Food food) {
        FOODS.put(id, food);
        MOD_IDS.add(id);
    }

    /** Removes every mod food entry (used by hot reload). */
    public static void clearDynamic() {
        for (int id : MOD_IDS) {
            FOODS.remove(id);
        }
        MOD_IDS.clear();
    }

    /** The nutrition for this item id, or null when it is not edible. */
    public static Food get(int id) {
        return FOODS.get(id);
    }

    public static boolean isFood(int id) {
        return FOODS.containsKey(id);
    }
}
