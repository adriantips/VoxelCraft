package com.minecraft.client;

import com.minecraft.item.ArmorMaterial;
import com.minecraft.item.ArmorType;
import com.minecraft.item.ItemRegistry;
import com.minecraft.world.BlockRegistry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Static catalog of every block and item offered in the creative menu, grouped
 * into the Java-Edition tab set. Content is limited to what this build actually
 * registers, so empty categories (food, spawn eggs) simply render no entries.
 */
public final class CreativeInventory {

    /** The tab order across the top of the creative menu. */
    public static final String[] TABS = {
            "Building Blocks", "Colored Blocks", "Natural", "Functional",
            "Redstone", "Tools & Weapons", "Combat", "Food & Drinks",
            "Ingredients", "Spawn Eggs", "Operator Utilities", "Search"
    };

    private static final Map<String, int[]> CONTENTS = new LinkedHashMap<>();

    static {
        CONTENTS.put("Building Blocks", new int[]{
                BlockRegistry.STONE, BlockRegistry.COBBLESTONE, BlockRegistry.PLANKS,
                BlockRegistry.GLASS, BlockRegistry.OBSIDIAN, BlockRegistry.NETHER_BRICK,
                BlockRegistry.END_STONE, BlockRegistry.GLOWSTONE,
        });
        CONTENTS.put("Colored Blocks", new int[]{
                BlockRegistry.WOOL,
        });
        CONTENTS.put("Natural", new int[]{
                BlockRegistry.GRASS, BlockRegistry.DIRT, BlockRegistry.SAND,
                BlockRegistry.GRAVEL, BlockRegistry.LOG, BlockRegistry.LEAVES,
                BlockRegistry.COAL_ORE, BlockRegistry.IRON_ORE, BlockRegistry.GOLD_ORE,
                BlockRegistry.DIAMOND_ORE, BlockRegistry.REDSTONE_ORE,
                BlockRegistry.NETHERRACK, BlockRegistry.SOUL_SAND,
                BlockRegistry.WATER, BlockRegistry.LAVA, BlockRegistry.FARMLAND,
        });
        CONTENTS.put("Functional", new int[]{
                BlockRegistry.CRAFTING_TABLE, BlockRegistry.FURNACE, BlockRegistry.GLASS,
                ItemRegistry.BED, ItemRegistry.WOODEN_DOOR,
        });
        CONTENTS.put("Redstone", new int[]{
                ItemRegistry.REDSTONE_DUST, BlockRegistry.REDSTONE_TORCH,
                BlockRegistry.LEVER, BlockRegistry.STONE_BUTTON,
                BlockRegistry.REDSTONE_LAMP, BlockRegistry.REDSTONE_BLOCK,
        });
        CONTENTS.put("Tools & Weapons", new int[]{
                ItemRegistry.WOODEN_PICKAXE, ItemRegistry.WOODEN_AXE, ItemRegistry.WOODEN_SHOVEL, ItemRegistry.WOODEN_HOE,
                ItemRegistry.STONE_PICKAXE, ItemRegistry.STONE_AXE, ItemRegistry.STONE_SHOVEL, ItemRegistry.STONE_HOE,
                ItemRegistry.IRON_PICKAXE, ItemRegistry.IRON_AXE, ItemRegistry.IRON_SHOVEL, ItemRegistry.IRON_HOE,
                ItemRegistry.DIAMOND_PICKAXE, ItemRegistry.DIAMOND_AXE, ItemRegistry.DIAMOND_SHOVEL, ItemRegistry.DIAMOND_HOE,
                ItemRegistry.GOLD_PICKAXE, ItemRegistry.GOLD_AXE, ItemRegistry.GOLD_SHOVEL, ItemRegistry.GOLD_HOE,
                ItemRegistry.FLINT_AND_STEEL,
        });
        CONTENTS.put("Combat", combatItems());
        CONTENTS.put("Food & Drinks", new int[]{
                ItemRegistry.RAW_PORKCHOP, ItemRegistry.RAW_BEEF, ItemRegistry.RAW_CHICKEN,
                ItemRegistry.RAW_MUTTON, ItemRegistry.ROTTEN_FLESH, ItemRegistry.EGG,
                ItemRegistry.BREAD, ItemRegistry.COOKED_BEEF, ItemRegistry.COOKED_PORKCHOP,
                ItemRegistry.COOKED_CHICKEN, ItemRegistry.COOKED_MUTTON,
                ItemRegistry.RAW_COD, ItemRegistry.COOKED_COD,
                ItemRegistry.RAW_SALMON, ItemRegistry.COOKED_SALMON,
        });
        CONTENTS.put("Ingredients", new int[]{
                ItemRegistry.STICK, ItemRegistry.COAL, ItemRegistry.DIAMOND,
                ItemRegistry.IRON_INGOT, ItemRegistry.GOLD_INGOT, ItemRegistry.REDSTONE_DUST,
                ItemRegistry.LEATHER, ItemRegistry.FEATHER,
                ItemRegistry.SEEDS, ItemRegistry.WHEAT,
        });
        CONTENTS.put("Spawn Eggs", new int[]{});
        CONTENTS.put("Operator Utilities", new int[]{
                BlockRegistry.BEDROCK, BlockRegistry.COMMAND_BLOCK,
        });
    }

    private CreativeInventory() {
    }

    /** Swords followed by every armor tier's four pieces, in tier order. */
    private static int[] combatItems() {
        List<Integer> ids = new ArrayList<>();
        for (int sword : new int[]{ItemRegistry.WOODEN_SWORD, ItemRegistry.STONE_SWORD,
                ItemRegistry.IRON_SWORD, ItemRegistry.DIAMOND_SWORD, ItemRegistry.GOLD_SWORD}) {
            ids.add(sword);
        }
        for (ArmorMaterial material : ArmorMaterial.values()) {
            for (ArmorType type : ArmorType.values()) {
                ids.add(material.id(type));
            }
        }
        int[] arr = new int[ids.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = ids.get(i);
        }
        return arr;
    }

    /** All ids in the named tab; the Search tab returns every catalogued id. */
    public static int[] forTab(String tab) {
        if ("Search".equals(tab)) {
            return all();
        }
        int[] ids = CONTENTS.get(tab);
        return ids == null ? new int[0] : ids;
    }

    /** Distinct ids across every populated tab, in tab order. */
    public static int[] all() {
        List<Integer> out = new ArrayList<>();
        for (int[] ids : CONTENTS.values()) {
            for (int id : ids) {
                if (!out.contains(id)) {
                    out.add(id);
                }
            }
        }
        int[] arr = new int[out.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = out.get(i);
        }
        return arr;
    }

    /** Ids whose display name contains {@code query} (case-insensitive). */
    public static int[] search(String query) {
        String q = query.toLowerCase().trim();
        if (q.isEmpty()) {
            return all();
        }
        List<Integer> out = new ArrayList<>();
        for (int id : all()) {
            if (ItemRegistry.name(id).toLowerCase().contains(q)) {
                out.add(id);
            }
        }
        int[] arr = new int[out.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = out.get(i);
        }
        return arr;
    }
}
