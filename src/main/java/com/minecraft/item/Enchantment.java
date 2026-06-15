package com.minecraft.item;

/**
 * The enchantments this build supports. Each has a stable tag key (stored in
 * {@link ItemStack} metadata), a display name and a maximum level. Only the
 * tool/weapon enchantments can currently be applied — the build has no armor or
 * bow items, so Protection, Feather Falling, Infinity and Power are defined for
 * completeness but never offered.
 */
public enum Enchantment {
    EFFICIENCY("eff", "Efficiency", 5),
    UNBREAKING("unb", "Unbreaking", 3),
    FORTUNE("for", "Fortune", 3),
    SILK_TOUCH("silk", "Silk Touch", 1),
    SHARPNESS("sharp", "Sharpness", 5),
    KNOCKBACK("kb", "Knockback", 2),
    PROTECTION("prot", "Protection", 4),
    FEATHER_FALLING("ff", "Feather Falling", 4),
    INFINITY("inf", "Infinity", 1),
    POWER("pow", "Power", 5);

    public final String key;
    public final String displayName;
    public final int maxLevel;

    Enchantment(String key, String displayName, int maxLevel) {
        this.key = key;
        this.displayName = displayName;
        this.maxLevel = maxLevel;
    }

    /** Resolves an enchantment by its stored key, or null. */
    public static Enchantment byKey(String key) {
        for (Enchantment e : values()) {
            if (e.key.equals(key)) {
                return e;
            }
        }
        return null;
    }

    /** Whether this enchantment can sit on the given item id. */
    public boolean canApplyTo(int itemId) {
        Item item = ItemRegistry.get(itemId);
        if (item == null) {
            return false;
        }
        ToolType t = item.toolType;
        return switch (this) {
            case EFFICIENCY -> t == ToolType.PICKAXE || t == ToolType.AXE || t == ToolType.SHOVEL;
            case UNBREAKING -> item.isTool();
            case FORTUNE -> t == ToolType.PICKAXE || t == ToolType.SHOVEL;
            case SILK_TOUCH -> t == ToolType.PICKAXE;
            case SHARPNESS, KNOCKBACK -> t == ToolType.SWORD;
            // No armor or bow items exist yet, so these never apply.
            default -> false;
        };
    }

    /** Display name with a roman numeral level (no numeral for level 1 max). */
    public String label(int level) {
        return maxLevel == 1 ? displayName : displayName + " " + roman(level);
    }

    private static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> Integer.toString(n);
        };
    }
}
