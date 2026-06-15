package com.minecraft.village;

import com.minecraft.item.ItemRegistry;
import com.minecraft.world.BlockRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The blacksmith chest loot table: 3–8 rolls from a weighted pool, each
 * yielding an {id, count} stack. Deterministic for a given RNG so a village's
 * loot is stable across generation and save round-trips.
 */
public final class BlacksmithLoot {

    /** One weighted entry: item id, weight, and inclusive count range. */
    private record Entry(int id, int weight, int minCount, int maxCount) {
    }

    private static final Entry[] POOL = {
            new Entry(ItemRegistry.IRON_INGOT, 10, 1, 5),
            new Entry(ItemRegistry.GOLD_INGOT, 4, 1, 3),
            new Entry(ItemRegistry.IRON_SWORD, 5, 1, 1),
            new Entry(ItemRegistry.IRON_PICKAXE, 5, 1, 1),
            new Entry(ItemRegistry.IRON_BOOTS, 3, 1, 1),
            new Entry(ItemRegistry.IRON_HELMET, 3, 1, 1),
            new Entry(ItemRegistry.IRON_CHESTPLATE, 3, 1, 1),
            new Entry(ItemRegistry.DIAMOND, 2, 1, 1),
            new Entry(BlockRegistry.OBSIDIAN, 2, 1, 4),
            new Entry(ItemRegistry.BREAD, 8, 1, 3),
            new Entry(ItemRegistry.APPLE, 5, 1, 5),
            new Entry(ItemRegistry.OAK_SAPLING, 5, 3, 7),
            new Entry(ItemRegistry.SADDLE, 3, 1, 1),
    };

    private static final int TOTAL_WEIGHT;

    static {
        int sum = 0;
        for (Entry e : POOL) {
            sum += e.weight;
        }
        TOTAL_WEIGHT = sum;
    }

    private BlacksmithLoot() {
    }

    /** Rolls 3–8 weighted stacks as {id, count} pairs. */
    public static List<int[]> roll(Random rng) {
        int rolls = 3 + rng.nextInt(6); // 3..8
        List<int[]> loot = new ArrayList<>(rolls);
        for (int i = 0; i < rolls; i++) {
            Entry e = pick(rng);
            int count = e.minCount + rng.nextInt(e.maxCount - e.minCount + 1);
            loot.add(new int[]{e.id, count});
        }
        return loot;
    }

    private static Entry pick(Random rng) {
        int roll = rng.nextInt(TOTAL_WEIGHT);
        for (Entry e : POOL) {
            roll -= e.weight;
            if (roll < 0) {
                return e;
            }
        }
        return POOL[0];
    }
}
