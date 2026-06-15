package com.minecraft.village;

import com.minecraft.item.ItemRegistry;
import com.minecraft.world.BlockRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The blacksmith chest loot table bounds and determinism. */
class BlacksmithLootTest {

    @Test
    void rollSizeAndCountsAreInRange() {
        Random rng = new Random(1);
        for (int trial = 0; trial < 200; trial++) {
            List<int[]> loot = BlacksmithLoot.roll(rng);
            assertTrue(loot.size() >= 3 && loot.size() <= 8,
                    "roll size out of range: " + loot.size());
            for (int[] stack : loot) {
                assertTrue(stack[1] >= 1 && stack[1] <= 7, "count out of range: " + stack[1]);
                assertTrue(isKnown(stack[0]), "unknown loot id: " + stack[0]);
            }
        }
    }

    private static boolean isKnown(int id) {
        if (ItemRegistry.isBlock(id)) {
            return BlockRegistry.get(id).id == id;
        }
        return ItemRegistry.get(id) != null;
    }

    @Test
    void rollIsDeterministicForSameSeed() {
        List<int[]> a = BlacksmithLoot.roll(new Random(77));
        List<int[]> b = BlacksmithLoot.roll(new Random(77));
        assertEquals(a.size(), b.size());
        for (int i = 0; i < a.size(); i++) {
            assertEquals(a.get(i)[0], b.get(i)[0]);
            assertEquals(a.get(i)[1], b.get(i)[1]);
        }
    }

    @Test
    void commonItemsDominateOverRareOnes() {
        Random rng = new Random(5);
        int iron = 0;
        int diamond = 0;
        for (int i = 0; i < 4000; i++) {
            for (int[] stack : BlacksmithLoot.roll(rng)) {
                if (stack[0] == ItemRegistry.IRON_INGOT) {
                    iron++;
                } else if (stack[0] == ItemRegistry.DIAMOND) {
                    diamond++;
                }
            }
        }
        // Iron (weight 10) should clearly outnumber diamond (weight 2).
        assertTrue(iron > diamond * 2, "iron=" + iron + " diamond=" + diamond);
    }
}
