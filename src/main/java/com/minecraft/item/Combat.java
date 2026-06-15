package com.minecraft.item;

/** Beta-era melee damage values (half-hearts). */
public final class Combat {

    private Combat() {
    }

    public static int attackDamage(ItemStack held) {
        Item item = held == null ? null : ItemRegistry.get(held.id());
        if (item == null || !item.isTool()) {
            return 1;
        }
        if (item.toolType == ToolType.SWORD) {
            return switch (item.tier) {
                case WOOD, GOLD -> 4;
                case STONE -> 5;
                case IRON -> 6;
                case DIAMOND -> 7;
            };
        }
        return switch (item.toolType) {
            case AXE -> 3;
            case PICKAXE -> 2;
            default -> 1;
        };
    }
}
