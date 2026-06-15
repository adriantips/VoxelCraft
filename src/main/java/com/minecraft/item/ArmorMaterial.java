package com.minecraft.item;

import com.minecraft.world.BlockRegistry;

/**
 * Armor tiers. The five vanilla-faithful metals (leather, iron, gold, diamond)
 * keep their Beta item ids; the build also adds non-vanilla ore tiers (wood,
 * coal, redstone, lapis, emerald) slotted into a clean defense ladder so every
 * ore can be worn. Each tier covers four pieces ({@link ArmorType}).
 *
 * <p>Defense follows the modern per-piece convention: every armor point cuts
 * 4% of incoming damage, capped at 20 points (80%). Durability uses the legacy
 * factor model: per-piece uses = {@code durabilityFactor * pieceFactor}.
 */
public enum ArmorMaterial {
    //          prefix       baseId  defense{H,C,L,B}   durFactor  ingredient                tint r,  g,   b
    WOOD(     "Wooden",      426, new int[]{1, 2, 1, 1},  3, BlockRegistry.PLANKS,      150, 111,  51),
    LEATHER(  "Leather",     298, new int[]{1, 3, 2, 1},  5, ItemRegistry.LEATHER,      165, 115,  80),
    COAL(     "Coal",        430, new int[]{1, 3, 2, 1},  4, ItemRegistry.COAL,          55,  55,  60),
    IRON(     "Iron",        306, new int[]{2, 6, 5, 2}, 15, ItemRegistry.IRON_INGOT,   224, 224, 228),
    GOLD(     "Golden",      314, new int[]{2, 5, 3, 1},  7, ItemRegistry.GOLD_INGOT,   250, 218,  90),
    REDSTONE( "Redstone",    434, new int[]{2, 4, 3, 1},  8, ItemRegistry.REDSTONE_DUST, 200,  44,  44),
    LAPIS(    "Lapis",       438, new int[]{2, 5, 4, 1}, 10, ItemRegistry.LAPIS,         46,  78, 196),
    DIAMOND(  "Diamond",     310, new int[]{3, 8, 6, 3}, 33, ItemRegistry.DIAMOND,       93, 236, 211),
    EMERALD(  "Emerald",     442, new int[]{3, 7, 5, 2}, 20, ItemRegistry.EMERALD,       80, 210, 120);

    /** Per-piece durability multipliers, indexed by {@link ArmorType#ordinal()}. */
    private static final int[] PIECE_DURABILITY = {11, 16, 15, 13};

    public final String prefix;
    /** Item id of the helmet; other pieces are {@code baseId + type.ordinal()}. */
    public final int baseId;
    private final int[] defense;
    private final int durabilityFactor;
    /** Item/block id consumed when crafting any piece of this tier. */
    public final int ingredient;
    public final int tintR;
    public final int tintG;
    public final int tintB;

    ArmorMaterial(String prefix, int baseId, int[] defense, int durabilityFactor,
                  int ingredient, int tintR, int tintG, int tintB) {
        this.prefix = prefix;
        this.baseId = baseId;
        this.defense = defense;
        this.durabilityFactor = durabilityFactor;
        this.ingredient = ingredient;
        this.tintR = tintR;
        this.tintG = tintG;
        this.tintB = tintB;
    }

    public int id(ArmorType type) {
        return baseId + type.ordinal();
    }

    /** Armor points contributed by this piece (4% damage reduction each). */
    public int defense(ArmorType type) {
        return defense[type.ordinal()];
    }

    /** Number of hits this piece survives before breaking. */
    public int durability(ArmorType type) {
        return durabilityFactor * PIECE_DURABILITY[type.ordinal()];
    }

    public String displayName(ArmorType type) {
        return prefix + " " + type.title;
    }
}
