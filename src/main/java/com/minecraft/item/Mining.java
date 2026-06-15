package com.minecraft.item;

import com.minecraft.block.Block;

/**
 * Beta-era block breaking math: progress accumulates per tick while the
 * button is held; the block breaks at 1.0.
 */
public final class Mining {

    private Mining() {
    }

    /** True when breaking this block with the held stack yields its drop. */
    public static boolean canHarvest(Block block, ItemStack held) {
        if (block.harvestLevel < 0) {
            return true;
        }
        Item item = held == null ? null : ItemRegistry.get(held.id());
        return item != null && item.isTool()
                && item.toolType == block.effectiveTool
                && item.tier.harvestLevel >= block.harvestLevel;
    }

    /**
     * Break progress added per game tick (20 TPS). Matches Minecraft:
     * speed / hardness / 30 when the block is harvestable with what is held,
     * speed / hardness / 100 when it will break but drop nothing.
     */
    public static double progressPerTick(Block block, ItemStack held) {
        if (block.unbreakable()) {
            return 0;
        }
        if (block.hardness == 0) {
            return 1;
        }
        double speed = 1;
        Item item = held == null ? null : ItemRegistry.get(held.id());
        if (item != null && item.isTool() && item.toolType == block.effectiveTool) {
            speed = item.tier.speed * Enchantments.miningMultiplier(held);
        }
        double divisor = canHarvest(block, held) ? 30 : 100;
        return speed / block.hardness / divisor;
    }

    /** Tool wear from breaking one block: swords dull twice as fast, hoes never. */
    public static int durabilityCost(ItemStack held) {
        Item item = held == null ? null : ItemRegistry.get(held.id());
        if (item == null || !item.isTool()) {
            return 0;
        }
        return switch (item.toolType) {
            case SWORD -> 2;
            case HOE -> 0;
            default -> 1;
        };
    }
}
