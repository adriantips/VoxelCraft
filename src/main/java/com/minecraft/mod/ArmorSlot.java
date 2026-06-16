package com.minecraft.mod;

import com.minecraft.item.ArmorType;

/**
 * Wearable armor slot exposed to mods. Mirrors the game's {@link ArmorType};
 * kept as a distinct public enum so the mod API surface stays stable if the
 * internal type changes.
 */
public enum ArmorSlot {
    HELMET(ArmorType.HELMET),
    CHESTPLATE(ArmorType.CHESTPLATE),
    LEGGINGS(ArmorType.LEGGINGS),
    BOOTS(ArmorType.BOOTS);

    private final ArmorType type;

    ArmorSlot(ArmorType type) {
        this.type = type;
    }

    public ArmorType toArmorType() {
        return type;
    }
}
