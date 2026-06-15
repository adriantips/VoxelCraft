package com.minecraft.item;

import com.minecraft.entity.GameMode;
import com.minecraft.entity.Player;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.Dimension;
import com.minecraft.world.SaveLoad;
import com.minecraft.world.World;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeBookTest {

    private static CraftingManager.RecipeEntry find(int resultId) {
        for (CraftingManager.RecipeEntry entry : CraftingManager.recipes()) {
            if (entry.result.id() == resultId) {
                return entry;
            }
        }
        return null;
    }

    @Test
    void recipesAreExposedWithStableIds() {
        assertTrue(CraftingManager.recipeCount() > 0);
        for (int i = 0; i < CraftingManager.recipeCount(); i++) {
            assertEquals(i, CraftingManager.recipes().get(i).id);
            assertNotNull(CraftingManager.recipe(i));
        }
    }

    @Test
    void shapedLayoutPlacesIngredients() {
        CraftingManager.RecipeEntry table = find(BlockRegistry.CRAFTING_TABLE);
        assertNotNull(table);
        int[] layout = table.layout(2);
        for (int cell : layout) {
            assertEquals(BlockRegistry.PLANKS, cell, "2x2 plank square fills every cell");
        }
        assertTrue(table.fitsIn2x2());
    }

    @Test
    void threeByThreeRecipeDoesNotFitTwoByTwo() {
        CraftingManager.RecipeEntry furnace = find(BlockRegistry.FURNACE);
        assertNotNull(furnace);
        assertFalse(furnace.fitsIn2x2(), "the furnace needs the full 3x3 grid");
        int[] layout = furnace.layout(3);
        assertEquals(0, layout[4], "centre cell is the empty hole");
        assertEquals(8, furnace.ingredients().length, "eight cobblestone around the ring");
    }

    @Test
    void shapelessLayoutFillsReadingOrder() {
        CraftingManager.RecipeEntry planks = find(BlockRegistry.PLANKS);
        assertNotNull(planks);
        assertTrue(planks.fitsIn2x2());
        assertEquals(1, planks.ingredients().length);
        assertEquals(BlockRegistry.LOG, planks.layout(2)[0]);
    }

    @Test
    void canCraftChecksIngredientQuantities() {
        CraftingManager.RecipeEntry table = find(BlockRegistry.CRAFTING_TABLE);
        Inventory inventory = new Inventory();
        inventory.add(BlockRegistry.PLANKS, 3);
        assertFalse(CraftingManager.canCraft(table, inventory), "three planks is not enough");
        inventory.add(BlockRegistry.PLANKS, 1);
        assertTrue(CraftingManager.canCraft(table, inventory), "four planks crafts the table");
    }

    @Test
    void pickingUpAnIngredientUnlocksItsRecipes() {
        World world = new World(1L);
        Player player = new Player(world);
        CraftingManager.RecipeEntry planks = find(BlockRegistry.PLANKS);
        assertFalse(player.isRecipeUnlocked(planks.id), "nothing unlocked at first");
        player.inventory.add(BlockRegistry.LOG, 1);
        player.discoverRecipes();
        assertTrue(player.isRecipeUnlocked(planks.id), "holding a log unlocks the planks recipe");
    }

    @Test
    void creativeUnlocksEverything() {
        World world = new World(1L);
        Player player = new Player(world);
        player.gameMode = GameMode.CREATIVE;
        player.discoverRecipes();
        assertEquals(CraftingManager.recipeCount(), player.unlockedRecipes().size());
    }

    @Test
    void unlockedRecipesSurviveSaveLoad(@TempDir File dir) {
        SaveLoad save = new SaveLoad(dir);
        World world = new World(5L);
        Player player = new Player(world);
        player.unlockRecipe(0);
        player.unlockRecipe(2);
        player.setPosition(8.5, 70, 8.5);
        save.saveLevel(5L, 8.5, 8.5, player, Map.of(Dimension.OVERWORLD, world));

        SaveLoad.LevelData data = save.loadLevel();
        assertEquals(2, data.recipes.length);
        java.util.Set<Integer> restored = new java.util.HashSet<>();
        for (int id : data.recipes) {
            restored.add(id);
        }
        assertTrue(restored.contains(0) && restored.contains(2));
    }
}
