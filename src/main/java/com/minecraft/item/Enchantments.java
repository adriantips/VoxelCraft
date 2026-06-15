package com.minecraft.item;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * Reads and writes enchantment data and a custom name on an {@link ItemStack},
 * encoding both in the stack's opaque tag string as {@code name|key:lvl,key:lvl}.
 * Also computes the in-game effects of each enchantment.
 */
public final class Enchantments {

    /** Parsed view of a stack's tag. */
    public static final class Data {
        public String name = "";
        public final Map<Enchantment, Integer> levels = new EnumMap<>(Enchantment.class);
    }

    private Enchantments() {
    }

    public static Data parse(ItemStack stack) {
        Data data = new Data();
        if (stack == null || stack.tag() == null) {
            return data;
        }
        String tag = stack.tag();
        int bar = tag.indexOf('|');
        String namePart = bar >= 0 ? tag.substring(0, bar) : "";
        String enchPart = bar >= 0 ? tag.substring(bar + 1) : tag;
        data.name = namePart;
        for (String entry : enchPart.split(",")) {
            int colon = entry.indexOf(':');
            if (colon <= 0) {
                continue;
            }
            Enchantment e = Enchantment.byKey(entry.substring(0, colon));
            if (e != null) {
                try {
                    data.levels.put(e, Integer.parseInt(entry.substring(colon + 1)));
                } catch (NumberFormatException ignored) {
                    // skip malformed entry
                }
            }
        }
        return data;
    }

    public static void write(ItemStack stack, Data data) {
        StringBuilder sb = new StringBuilder();
        sb.append(data.name == null ? "" : data.name).append('|');
        boolean first = true;
        for (Map.Entry<Enchantment, Integer> e : data.levels.entrySet()) {
            if (e.getValue() <= 0) {
                continue;
            }
            if (!first) {
                sb.append(',');
            }
            sb.append(e.getKey().key).append(':').append(e.getValue());
            first = false;
        }
        String tag = sb.toString();
        stack.setTag(tag.equals("|") ? null : tag);
    }

    public static int level(ItemStack stack, Enchantment e) {
        return parse(stack).levels.getOrDefault(e, 0);
    }

    public static Map<Enchantment, Integer> all(ItemStack stack) {
        return parse(stack).levels;
    }

    public static boolean isEnchanted(ItemStack stack) {
        return !parse(stack).levels.isEmpty();
    }

    public static String customName(ItemStack stack) {
        return parse(stack).name;
    }

    public static void setCustomName(ItemStack stack, String name) {
        Data data = parse(stack);
        data.name = name == null ? "" : name;
        write(stack, data);
    }

    /** Adds (or upgrades to) an enchantment, honoring mutual exclusivity. */
    public static void apply(ItemStack stack, Enchantment e, int level) {
        Data data = parse(stack);
        if (e == Enchantment.FORTUNE) {
            data.levels.remove(Enchantment.SILK_TOUCH);
        } else if (e == Enchantment.SILK_TOUCH) {
            data.levels.remove(Enchantment.FORTUNE);
        }
        int capped = Math.min(level, e.maxLevel);
        if (capped > data.levels.getOrDefault(e, 0)) {
            data.levels.put(e, capped);
        }
        write(stack, data);
    }

    // ---- effects --------------------------------------------------------

    /** Mining-speed multiplier from Efficiency (1 + level² above the base). */
    public static float miningMultiplier(ItemStack stack) {
        int lvl = level(stack, Enchantment.EFFICIENCY);
        return lvl <= 0 ? 1f : 1f + 1f + lvl * lvl;
    }

    /** Ore drop multiplier from Fortune: 1 + random(0..level). */
    public static int fortuneMultiplier(ItemStack stack, Random random) {
        int lvl = level(stack, Enchantment.FORTUNE);
        return lvl <= 0 ? 1 : 1 + random.nextInt(lvl + 1);
    }

    public static boolean hasSilkTouch(ItemStack stack) {
        return level(stack, Enchantment.SILK_TOUCH) > 0;
    }

    /** Bonus melee damage from Sharpness (1.25 per level, rounded). */
    public static int sharpnessBonus(ItemStack stack) {
        int lvl = level(stack, Enchantment.SHARPNESS);
        return lvl <= 0 ? 0 : (int) Math.round(1.25 * lvl);
    }

    public static int knockbackLevel(ItemStack stack) {
        return level(stack, Enchantment.KNOCKBACK);
    }

    /**
     * Durability points actually spent given Unbreaking: each point is ignored
     * with probability {@code level/(level+1)}.
     */
    public static int durabilityAfterUnbreaking(ItemStack stack, int cost, Random random) {
        int lvl = level(stack, Enchantment.UNBREAKING);
        if (lvl <= 0) {
            return cost;
        }
        int applied = 0;
        for (int i = 0; i < cost; i++) {
            if (random.nextInt(lvl + 1) == 0) {
                applied++;
            }
        }
        return applied;
    }
}
