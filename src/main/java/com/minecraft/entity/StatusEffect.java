package com.minecraft.entity;

/**
 * Timed status effects the player can carry. Kept deliberately small — only the
 * raid-related effects are modeled. Each has a HUD tint for its banner icon.
 */
public enum StatusEffect {
    /** Granted by killing a pillager captain; triggers a raid in a village. */
    BAD_OMEN("Bad Omen", 0.20f, 0.20f, 0.28f),
    /** Granted by winning a raid; discounts villager trades by 30%. */
    HERO_OF_VILLAGE("Hero of the Village", 0.85f, 0.75f, 0.30f);

    public final String displayName;
    public final float iconR;
    public final float iconG;
    public final float iconB;

    StatusEffect(String displayName, float r, float g, float b) {
        this.displayName = displayName;
        this.iconR = r;
        this.iconG = g;
        this.iconB = b;
    }
}
