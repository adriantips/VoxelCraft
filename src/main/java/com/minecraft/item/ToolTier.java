package com.minecraft.item;

/**
 * Tool material tiers with Beta-era stats. {@code harvestLevel} gates which
 * ores drop (wood 0, stone 1, iron 2...); gold mines fast but harvests like
 * wood and wears out almost immediately.
 */
public enum ToolTier {
    WOOD(0, 2f, 59),
    STONE(1, 4f, 131),
    IRON(2, 6f, 250),
    DIAMOND(3, 8f, 1561),
    GOLD(0, 12f, 32);

    public final int harvestLevel;
    public final float speed;
    public final int durability;

    ToolTier(int harvestLevel, float speed, int durability) {
        this.harvestLevel = harvestLevel;
        this.speed = speed;
        this.durability = durability;
    }
}
