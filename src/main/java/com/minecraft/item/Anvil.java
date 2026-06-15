package com.minecraft.item;

import java.util.Map;

/**
 * Anvil combine, book-application and rename logic, kept separate from the
 * {@link com.minecraft.client.AnvilScreen} GUI so it can be unit tested. All
 * methods are pure: inputs are never mutated, the result carries a fresh output
 * stack and the experience-level cost to apply it.
 */
public final class Anvil {

    /** Output of an anvil operation and the XP level cost to take it. */
    public record Result(ItemStack output, int xpCost) {
    }

    private Anvil() {
    }

    /**
     * Computes the anvil output for a left item, an optional right item or
     * enchanted book, and an optional rename. Merges enchantments (higher level
     * wins for duplicates, capped at each enchantment's max). XP cost is the sum
     * of the sacrifice's enchantment levels plus one level when renaming.
     * Returns null when nothing would change or the combination is invalid.
     */
    public static Result combine(ItemStack left, ItemStack right, String rename) {
        if (left == null || left.isEmpty()) {
            return null;
        }
        ItemStack out = left.copy();
        int cost = 0;
        boolean changed = false;

        if (right != null && !right.isEmpty()) {
            boolean book = right.id() == ItemRegistry.ENCHANTED_BOOK;
            if (!book && right.id() != left.id()) {
                return null; // can only combine matching items or apply a book
            }
            Enchantments.Data data = Enchantments.parse(out);
            for (Map.Entry<Enchantment, Integer> e : Enchantments.all(right).entrySet()) {
                Enchantment ench = e.getKey();
                int sacLevel = e.getValue();
                cost += sacLevel;
                if (!ench.canApplyTo(left.id())) {
                    continue; // enchantment does not belong on this item type
                }
                int current = data.levels.getOrDefault(ench, 0);
                int merged = Math.min(ench.maxLevel, Math.max(current, sacLevel));
                if (merged != current) {
                    data.levels.put(ench, merged);
                    changed = true;
                }
            }
            Enchantments.write(out, data);
        }

        String trimmed = rename == null ? "" : rename.trim();
        if (!trimmed.isEmpty() && !trimmed.equals(Enchantments.customName(left))) {
            Enchantments.setCustomName(out, trimmed);
            cost += 1;
            changed = true;
        }

        if (!changed) {
            return null;
        }
        return new Result(out, Math.max(1, cost));
    }
}
