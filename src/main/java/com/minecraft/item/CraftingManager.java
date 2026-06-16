package com.minecraft.item;

import com.minecraft.world.BlockRegistry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Shaped and shapeless crafting recipes, matched against a square grid of
 * ids (0 = empty). Shaped patterns match at any offset within the grid and
 * also horizontally mirrored, like Beta-era Minecraft.
 */
public final class CraftingManager {

    /** What a craft produces. */
    public record Result(int id, int count) {
    }

    private interface Recipe {
        Result match(int[][] box);
    }

    /**
     * Public metadata plus matcher for one recipe, indexed by a build-stable id
     * (its position in the registry). Carries enough layout to drive the recipe
     * book: the ingredient pattern, whether it fits a 2x2 grid, and a method to
     * lay the recipe into a craft grid for ghosting and auto-fill.
     */
    public static final class RecipeEntry {
        public final int id;
        public final Result result;
        public final boolean shaped;
        /** Shaped: height x width grid (0 = gap). Shapeless: a single 1xN row. */
        private final int[][] pattern;
        private final Recipe matcher;

        RecipeEntry(int id, Result result, boolean shaped, int[][] pattern, Recipe matcher) {
            this.id = id;
            this.result = result;
            this.shaped = shaped;
            this.pattern = pattern;
            this.matcher = matcher;
        }

        public int height() {
            return pattern.length;
        }

        public int width() {
            return pattern[0].length;
        }

        /** True when every ingredient fits inside a 2x2 craft grid. */
        public boolean fitsIn2x2() {
            if (shaped) {
                return pattern.length <= 2 && pattern[0].length <= 2;
            }
            int count = 0;
            for (int id : pattern[0]) {
                if (id != 0) {
                    count++;
                }
            }
            return count <= 4;
        }

        /** Flattened non-zero ingredient ids, with repeats. */
        public int[] ingredients() {
            int n = 0;
            for (int[] row : pattern) {
                for (int id : row) {
                    if (id != 0) {
                        n++;
                    }
                }
            }
            int[] out = new int[n];
            int i = 0;
            for (int[] row : pattern) {
                for (int id : row) {
                    if (id != 0) {
                        out[i++] = id;
                    }
                }
            }
            return out;
        }

        /**
         * Lays this recipe into a {@code gridSize x gridSize} craft grid as ids
         * (0 = empty): shaped recipes keep their shape at the top-left; shapeless
         * recipes fill cells in reading order.
         */
        public int[] layout(int gridSize) {
            int[] grid = new int[gridSize * gridSize];
            if (shaped) {
                for (int r = 0; r < pattern.length && r < gridSize; r++) {
                    for (int c = 0; c < pattern[r].length && c < gridSize; c++) {
                        grid[r * gridSize + c] = pattern[r][c];
                    }
                }
            } else {
                int cell = 0;
                for (int id : pattern[0]) {
                    if (id != 0 && cell < grid.length) {
                        grid[cell++] = id;
                    }
                }
            }
            return grid;
        }
    }

    private static final List<RecipeEntry> RECIPES = new ArrayList<>();

    static {
        shapeless(new Result(BlockRegistry.PLANKS, 4), BlockRegistry.LOG);
        shaped(new Result(ItemRegistry.STICK, 4), Map.of('P', BlockRegistry.PLANKS),
                "P",
                "P");
        shaped(new Result(BlockRegistry.CRAFTING_TABLE, 1), Map.of('P', BlockRegistry.PLANKS),
                "PP",
                "PP");
        shaped(new Result(BlockRegistry.FURNACE, 1), Map.of('C', BlockRegistry.COBBLESTONE),
                "CCC",
                "C C",
                "CCC");
        // Bread: three wheat in a row.
        shaped(new Result(ItemRegistry.BREAD, 1), Map.of('W', ItemRegistry.WHEAT),
                "WWW");
        // Bed: three wool over three planks.
        shaped(new Result(ItemRegistry.BED, 1),
                Map.of('W', BlockRegistry.WOOL, 'P', BlockRegistry.PLANKS),
                "WWW",
                "PPP");
        // Wooden door: two columns of planks, three tall (yields one door,
        // Beta-era). The grid is trimmed to its bounding box before matching,
        // so the empty third column is implicit.
        shaped(new Result(ItemRegistry.WOODEN_DOOR, 1), Map.of('P', BlockRegistry.PLANKS),
                "PP",
                "PP",
                "PP");
        // Book: a leather cover bound around wheat-fibre pages (improvised; the
        // build has no paper/sugarcane yet).
        shapeless(new Result(ItemRegistry.BOOK, 1),
                ItemRegistry.LEATHER, ItemRegistry.WHEAT, ItemRegistry.WHEAT);
        // Bookshelf: books shelved between plank rows.
        shaped(new Result(BlockRegistry.BOOKSHELF, 1),
                Map.of('P', BlockRegistry.PLANKS, 'B', ItemRegistry.BOOK),
                "PPP",
                "BBB",
                "PPP");
        // Enchanting table: book over diamonds and obsidian.
        shaped(new Result(BlockRegistry.ENCHANTING_TABLE, 1),
                Map.of('B', ItemRegistry.BOOK, 'D', ItemRegistry.DIAMOND, 'O', BlockRegistry.OBSIDIAN),
                " B ",
                "DOD",
                "OOO");
        // Anvil: iron (no iron block yet, so seven ingots).
        shaped(new Result(BlockRegistry.ANVIL, 1), Map.of('I', ItemRegistry.IRON_INGOT),
                "III",
                " I ",
                "III");
        // Block of Iron and its reverse, so iron golems can be built in survival.
        shaped(new Result(BlockRegistry.IRON_BLOCK, 1), Map.of('I', ItemRegistry.IRON_INGOT),
                "III",
                "III",
                "III");
        shapeless(new Result(ItemRegistry.IRON_INGOT, 9), BlockRegistry.IRON_BLOCK);
        // Carved pumpkin for golem heads is obtained directly as the Pumpkin block.

        toolSet(BlockRegistry.PLANKS,
                ItemRegistry.WOODEN_PICKAXE, ItemRegistry.WOODEN_AXE, ItemRegistry.WOODEN_SHOVEL,
                ItemRegistry.WOODEN_SWORD, ItemRegistry.WOODEN_HOE);
        toolSet(BlockRegistry.COBBLESTONE,
                ItemRegistry.STONE_PICKAXE, ItemRegistry.STONE_AXE, ItemRegistry.STONE_SHOVEL,
                ItemRegistry.STONE_SWORD, ItemRegistry.STONE_HOE);
        toolSet(ItemRegistry.IRON_INGOT,
                ItemRegistry.IRON_PICKAXE, ItemRegistry.IRON_AXE, ItemRegistry.IRON_SHOVEL,
                ItemRegistry.IRON_SWORD, ItemRegistry.IRON_HOE);
        toolSet(ItemRegistry.DIAMOND,
                ItemRegistry.DIAMOND_PICKAXE, ItemRegistry.DIAMOND_AXE, ItemRegistry.DIAMOND_SHOVEL,
                ItemRegistry.DIAMOND_SWORD, ItemRegistry.DIAMOND_HOE);
        toolSet(ItemRegistry.GOLD_INGOT,
                ItemRegistry.GOLD_PICKAXE, ItemRegistry.GOLD_AXE, ItemRegistry.GOLD_SHOVEL,
                ItemRegistry.GOLD_SWORD, ItemRegistry.GOLD_HOE);

        // Armor: every tier crafts a helmet, chestplate, leggings and boots from
        // its base ingredient, using the standard vanilla shapes.
        for (ArmorMaterial material : ArmorMaterial.values()) {
            armorSet(material);
        }
    }

    private CraftingManager() {
    }

    private static void armorSet(ArmorMaterial material) {
        Map<Character, Integer> key = Map.of('M', material.ingredient);
        shaped(new Result(material.id(ArmorType.HELMET), 1), key,
                "MMM",
                "M M");
        shaped(new Result(material.id(ArmorType.CHESTPLATE), 1), key,
                "M M",
                "MMM",
                "MMM");
        shaped(new Result(material.id(ArmorType.LEGGINGS), 1), key,
                "MMM",
                "M M",
                "M M");
        shaped(new Result(material.id(ArmorType.BOOTS), 1), key,
                "M M",
                "M M");
    }

    private static void toolSet(int material, int pickaxe, int axe, int shovel, int sword, int hoe) {
        Map<Character, Integer> key = Map.of('M', material, 'S', ItemRegistry.STICK);
        shaped(new Result(pickaxe, 1), key,
                "MMM",
                " S ",
                " S ");
        shaped(new Result(axe, 1), key,
                "MM",
                "MS",
                " S");
        shaped(new Result(shovel, 1), key,
                "M",
                "S",
                "S");
        shaped(new Result(sword, 1), key,
                "M",
                "M",
                "S");
        shaped(new Result(hoe, 1), key,
                "MM",
                " S",
                " S");
    }

    private static void shaped(Result result, Map<Character, Integer> key, String... rows) {
        int height = rows.length;
        int width = rows[0].length();
        int[][] pattern = new int[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char c = rows[y].charAt(x);
                pattern[y][x] = c == ' ' ? 0 : key.get(c);
            }
        }
        int[][] mirrored = new int[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                mirrored[y][x] = pattern[y][width - 1 - x];
            }
        }
        Recipe matcher = box -> {
            if (box.length != height || box[0].length != width) {
                return null;
            }
            if (Arrays.deepEquals(box, pattern) || Arrays.deepEquals(box, mirrored)) {
                return result;
            }
            return null;
        };
        RECIPES.add(new RecipeEntry(RECIPES.size(), result, true, pattern, matcher));
    }

    private static void shapeless(Result result, int... ingredients) {
        int[] wanted = ingredients.clone();
        Arrays.sort(wanted);
        Recipe matcher = box -> {
            List<Integer> present = new ArrayList<>();
            for (int[] row : box) {
                for (int id : row) {
                    if (id != 0) {
                        present.add(id);
                    }
                }
            }
            if (present.size() != wanted.length) {
                return null;
            }
            int[] got = present.stream().mapToInt(Integer::intValue).sorted().toArray();
            return Arrays.equals(got, wanted) ? result : null;
        };
        RECIPES.add(new RecipeEntry(RECIPES.size(), result, false,
                new int[][]{ingredients.clone()}, matcher));
    }

    /**
     * Matches the grid (row-major ids, {@code width * width} long, 0 = empty)
     * against all recipes.
     *
     * @return the crafting result, or null when nothing matches
     */
    public static Result match(int[] grid, int width) {
        int minX = width;
        int minY = width;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < width; y++) {
            for (int x = 0; x < width; x++) {
                if (grid[y * width + x] != 0) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0) {
            return null;
        }
        int[][] box = new int[maxY - minY + 1][maxX - minX + 1];
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                box[y - minY][x - minX] = grid[y * width + x];
            }
        }
        for (RecipeEntry recipe : RECIPES) {
            Result result = recipe.matcher.match(box);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    // ---- Mod registration ----------------------------------------------------

    /** Adds a shaped recipe from a mod (rows of single-char keys). */
    public static void addShaped(Result result, Map<Character, Integer> key, String... rows) {
        shaped(result, key, rows);
    }

    /** Adds a shapeless recipe from a mod. */
    public static void addShapeless(Result result, int... ingredients) {
        shapeless(result, ingredients);
    }

    /** Current recipe count; record before loading mods to undo later. */
    public static int size() {
        return RECIPES.size();
    }

    /** Removes recipes added after {@code size} (used by hot reload). */
    public static void truncate(int size) {
        while (RECIPES.size() > size) {
            RECIPES.remove(RECIPES.size() - 1);
        }
    }

    /** All recipes, in registry order; index equals {@link RecipeEntry#id}. */
    public static List<RecipeEntry> recipes() {
        return RECIPES;
    }

    /** The recipe with this id, or null if out of range. */
    public static RecipeEntry recipe(int id) {
        return id >= 0 && id < RECIPES.size() ? RECIPES.get(id) : null;
    }

    public static int recipeCount() {
        return RECIPES.size();
    }

    /**
     * True when {@code inventory} holds the full ingredient set (counting
     * quantities) needed to craft the recipe at least once.
     */
    public static boolean canCraft(RecipeEntry recipe, Inventory inventory) {
        java.util.Map<Integer, Integer> needed = new java.util.HashMap<>();
        for (int id : recipe.ingredients()) {
            needed.merge(id, 1, Integer::sum);
        }
        for (var entry : needed.entrySet()) {
            if (inventory.count(entry.getKey()) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }
}
