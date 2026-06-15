package com.minecraft.item;

import com.minecraft.world.BlockRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class CraftingManagerTest {

    private static int[] grid2(int a, int b, int c, int d) {
        return new int[]{a, b, c, d};
    }

    @Test
    void logCraftsPlanksAnywhereInTheGrid() {
        for (int cell = 0; cell < 4; cell++) {
            int[] grid = new int[4];
            grid[cell] = BlockRegistry.LOG;
            CraftingManager.Result result = CraftingManager.match(grid, 2);
            assertNotNull(result, "log in cell " + cell);
            assertEquals(BlockRegistry.PLANKS, result.id());
            assertEquals(4, result.count());
        }
    }

    @Test
    void planksOverPlanksCraftSticks() {
        int[] grid = grid2(BlockRegistry.PLANKS, 0, BlockRegistry.PLANKS, 0);
        CraftingManager.Result result = CraftingManager.match(grid, 2);
        assertNotNull(result);
        assertEquals(ItemRegistry.STICK, result.id());
        assertEquals(4, result.count());

        // Also in the right column.
        assertNotNull(CraftingManager.match(grid2(0, BlockRegistry.PLANKS, 0, BlockRegistry.PLANKS), 2));
        // But not side by side.
        assertNull(CraftingManager.match(grid2(BlockRegistry.PLANKS, BlockRegistry.PLANKS, 0, 0), 2));
    }

    @Test
    void fourPlanksCraftATable() {
        int[] grid = grid2(BlockRegistry.PLANKS, BlockRegistry.PLANKS,
                BlockRegistry.PLANKS, BlockRegistry.PLANKS);
        CraftingManager.Result result = CraftingManager.match(grid, 2);
        assertNotNull(result);
        assertEquals(BlockRegistry.CRAFTING_TABLE, result.id());
    }

    @Test
    void twoByTwoRecipesAlsoMatchInsideThreeByThree() {
        int p = BlockRegistry.PLANKS;
        // Bottom-right corner of a 3x3 grid.
        int[] grid = {
                0, 0, 0,
                0, p, p,
                0, p, p,
        };
        CraftingManager.Result result = CraftingManager.match(grid, 3);
        assertNotNull(result);
        assertEquals(BlockRegistry.CRAFTING_TABLE, result.id());
    }

    @Test
    void pickaxeRecipeMatchesOnlyInThreeWideGrid() {
        int p = BlockRegistry.PLANKS;
        int s = ItemRegistry.STICK;
        int[] grid = {
                p, p, p,
                0, s, 0,
                0, s, 0,
        };
        CraftingManager.Result result = CraftingManager.match(grid, 3);
        assertNotNull(result);
        assertEquals(ItemRegistry.WOODEN_PICKAXE, result.id());
        assertEquals(1, result.count());
    }

    @Test
    void axeRecipeMatchesMirrored() {
        int c = BlockRegistry.COBBLESTONE;
        int s = ItemRegistry.STICK;
        int[] normal = {
                c, c, 0,
                c, s, 0,
                0, s, 0,
        };
        int[] mirrored = {
                0, c, c,
                0, s, c,
                0, s, 0,
        };
        CraftingManager.Result a = CraftingManager.match(normal, 3);
        CraftingManager.Result b = CraftingManager.match(mirrored, 3);
        assertNotNull(a);
        assertNotNull(b);
        assertEquals(ItemRegistry.STONE_AXE, a.id());
        assertEquals(ItemRegistry.STONE_AXE, b.id());
    }

    @Test
    void swordRecipesUseEachMaterial() {
        int[][] materials = {
                {BlockRegistry.PLANKS, ItemRegistry.WOODEN_SWORD},
                {BlockRegistry.COBBLESTONE, ItemRegistry.STONE_SWORD},
                {ItemRegistry.IRON_INGOT, ItemRegistry.IRON_SWORD},
                {ItemRegistry.DIAMOND, ItemRegistry.DIAMOND_SWORD},
                {ItemRegistry.GOLD_INGOT, ItemRegistry.GOLD_SWORD},
        };
        for (int[] pair : materials) {
            int[] grid = {
                    0, pair[0], 0,
                    0, pair[0], 0,
                    0, ItemRegistry.STICK, 0,
            };
            CraftingManager.Result result = CraftingManager.match(grid, 3);
            assertNotNull(result);
            assertEquals(pair[1], result.id());
        }
    }

    @Test
    void shovelAndHoeRecipes() {
        int s = ItemRegistry.STICK;
        int i = ItemRegistry.IRON_INGOT;
        int[] shovel = {
                0, i, 0,
                0, s, 0,
                0, s, 0,
        };
        assertEquals(ItemRegistry.IRON_SHOVEL, CraftingManager.match(shovel, 3).id());
        int[] hoe = {
                i, i, 0,
                0, s, 0,
                0, s, 0,
        };
        assertEquals(ItemRegistry.IRON_HOE, CraftingManager.match(hoe, 3).id());
    }

    @Test
    void eightCobblestoneCraftAFurnace() {
        int c = BlockRegistry.COBBLESTONE;
        int[] grid = {
                c, c, c,
                c, 0, c,
                c, c, c,
        };
        CraftingManager.Result result = CraftingManager.match(grid, 3);
        assertNotNull(result);
        assertEquals(BlockRegistry.FURNACE, result.id());

        // The center must stay empty.
        grid[4] = c;
        assertNull(CraftingManager.match(grid, 3));
    }

    @Test
    void mixedMaterialsDoNotMatch() {
        int[] grid = {
                BlockRegistry.PLANKS, BlockRegistry.COBBLESTONE, BlockRegistry.PLANKS,
                0, ItemRegistry.STICK, 0,
                0, ItemRegistry.STICK, 0,
        };
        assertNull(CraftingManager.match(grid, 3));
    }

    @Test
    void emptyGridAndJunkMatchNothing() {
        assertNull(CraftingManager.match(new int[4], 2));
        assertNull(CraftingManager.match(grid2(BlockRegistry.DIRT, 0, 0, 0), 2));
        assertNull(CraftingManager.match(grid2(BlockRegistry.LOG, BlockRegistry.LOG, 0, 0), 2));
    }
}
