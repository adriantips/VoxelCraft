package com.minecraft.item;

/**
 * Nutrition for an edible item, with Beta/release-accurate values. Hunger is
 * measured in half-drumsticks (each point = half an icon); saturation gained
 * is {@code hunger * saturationModifier}.
 */
public record Food(int hungerRestored, float saturationModifier, boolean isRawMeat,
                   int eatDurationTicks, float nauseaChance, int nauseaSeconds) {

    /** Default eat time: 32 ticks (1.6 s). */
    public static final int DEFAULT_EAT_TICKS = 32;

    public Food(int hungerRestored, float saturationModifier) {
        this(hungerRestored, saturationModifier, false, DEFAULT_EAT_TICKS, 0f, 0);
    }
}
