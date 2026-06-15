package com.minecraft.entity;

/**
 * Player game mode. Survival is the default rules-driven experience; Creative
 * grants flight, infinite blocks, instant breaking and invincibility.
 */
public enum GameMode {
    SURVIVAL,
    CREATIVE;

    /** Parses a {@code /gamemode} argument (name, "c"/"s", or 0/1). */
    public static GameMode parse(String text) {
        if (text == null) {
            return null;
        }
        switch (text.trim().toLowerCase()) {
            case "creative", "c", "1" -> {
                return CREATIVE;
            }
            case "survival", "s", "0" -> {
                return SURVIVAL;
            }
            default -> {
                return null;
            }
        }
    }

    public GameMode other() {
        return this == SURVIVAL ? CREATIVE : SURVIVAL;
    }
}
