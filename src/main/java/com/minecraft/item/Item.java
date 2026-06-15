package com.minecraft.item;

/**
 * A non-block item definition. Blocks (ids 0-255) are defined in
 * {@link com.minecraft.world.BlockRegistry}; items live at 256+ following
 * Beta-era numeric ids.
 */
public class Item {

    public final int id;
    public final String name;
    /** Atlas tile drawn as a flat sprite in inventories and the hotbar. */
    public final int tile;
    public final int maxStack;
    public final ToolType toolType;
    /** Material tier; null for non-tools. */
    public final ToolTier tier;
    /** Armor tier and slot; both null for non-armor items. */
    public final ArmorMaterial armorMaterial;
    public final ArmorType armorType;

    public Item(int id, String name, int tile) {
        this(id, name, tile, 64, ToolType.NONE, null);
    }

    public Item(int id, String name, int tile, int maxStack, ToolType toolType, ToolTier tier) {
        this.id = id;
        this.name = name;
        this.tile = tile;
        this.maxStack = maxStack;
        this.toolType = toolType;
        this.tier = tier;
        this.armorMaterial = null;
        this.armorType = null;
    }

    /** Wearable armor piece; never stacks and carries no tool tier. */
    public Item(int id, String name, int tile, ArmorMaterial material, ArmorType type) {
        this.id = id;
        this.name = name;
        this.tile = tile;
        this.maxStack = 1;
        this.toolType = ToolType.NONE;
        this.tier = null;
        this.armorMaterial = material;
        this.armorType = type;
    }

    public boolean isTool() {
        return toolType != ToolType.NONE && tier != null;
    }

    public boolean isArmor() {
        return armorMaterial != null && armorType != null;
    }

    /** Armor points this piece grants when worn, or 0 for non-armor. */
    public int armorDefense() {
        return isArmor() ? armorMaterial.defense(armorType) : 0;
    }

    /** Hits this piece survives before breaking, or 0 for non-armor. */
    public int armorDurability() {
        return isArmor() ? armorMaterial.durability(armorType) : 0;
    }
}
