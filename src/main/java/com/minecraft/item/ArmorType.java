package com.minecraft.item;

/**
 * The four wearable armor slots. The ordinal doubles as the equip-slot index
 * (0 = helmet at the top, 3 = boots at the bottom) used by {@link Inventory}'s
 * armor array and the inventory screen.
 */
public enum ArmorType {
    HELMET("Helmet"),
    CHESTPLATE("Chestplate"),
    LEGGINGS("Leggings"),
    BOOTS("Boots");

    /** Capitalised noun for the item display name ("Iron " + title). */
    public final String title;

    ArmorType(String title) {
        this.title = title;
    }
}
