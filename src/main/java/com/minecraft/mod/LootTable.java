package com.minecraft.mod;

import com.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A weighted drop list for a modded entity. Each entry yields a random count in
 * {@code [min, max]} of an item id with an independent drop {@code chance}.
 * Build with {@link #builder()}; roll with {@link #roll(Random)}.
 */
public final class LootTable {

    public record Entry(int itemId, int min, int max, float chance) {
    }

    private final List<Entry> entries;

    private LootTable(List<Entry> entries) {
        this.entries = entries;
    }

    /** Rolls every entry independently and returns the produced stacks. */
    public List<ItemStack> roll(Random random) {
        List<ItemStack> out = new ArrayList<>();
        for (Entry e : entries) {
            if (random.nextFloat() <= e.chance()) {
                int count = e.min() + (e.max() > e.min() ? random.nextInt(e.max() - e.min() + 1) : 0);
                if (count > 0) {
                    out.add(new ItemStack(e.itemId(), count));
                }
            }
        }
        return out;
    }

    public List<Entry> entries() {
        return entries;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private final List<Entry> entries = new ArrayList<>();

        public Builder add(int itemId, int min, int max, float chance) {
            entries.add(new Entry(itemId, min, max, chance));
            return this;
        }

        public Builder always(int itemId, int count) {
            return add(itemId, count, count, 1.0f);
        }

        public LootTable build() {
            return new LootTable(List.copyOf(entries));
        }
    }
}
