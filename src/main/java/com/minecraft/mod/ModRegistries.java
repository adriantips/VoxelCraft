package com.minecraft.mod;

import com.minecraft.block.Block;
import com.minecraft.item.CraftingManager;
import com.minecraft.item.Food;
import com.minecraft.item.Foods;
import com.minecraft.item.Item;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.Smelting;
import com.minecraft.item.ToolTier;
import com.minecraft.item.ToolType;
import com.minecraft.texture.TextureAtlas;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared state behind every mod's registry façade: it translates the immutable
 * {@code *Definition} objects into real game registrations (numeric ids, atlas
 * tiles, crafting and smelting entries) and remembers string-id to numeric-id
 * mappings so {@code byId} lookups and duplicate detection work across mods.
 *
 * <p>{@link #reset()} undoes everything the mods added, which is how a hot
 * reload returns the game to a clean slate before re-running {@code onLoad}.
 */
public final class ModRegistries {

    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static final Map<String, EntityType> ENTITIES = new LinkedHashMap<>();

    /** First numeric entity id handed to mods (above the game's MobType range). */
    private static int nextEntityId = 1000;
    /** Recipe count before any mod loaded, so a reset can truncate cleanly. */
    private static int recipeBaseline = -1;

    private ModRegistries() {
    }

    /** Records the pristine recipe count once, before the first mod loads. */
    public static synchronized void captureBaseline() {
        if (recipeBaseline < 0) {
            recipeBaseline = CraftingManager.size();
        }
    }

    /** Undoes all mod registrations (blocks, items, recipes, food, entities). */
    public static synchronized void reset() {
        com.minecraft.world.BlockRegistry.clearDynamic();
        ItemRegistry.clearDynamic();
        Smelting.clearDynamic();
        Foods.clearDynamic();
        TextureAtlas.clearDynamic();
        if (recipeBaseline >= 0) {
            CraftingManager.truncate(recipeBaseline);
        }
        BLOCKS.clear();
        ITEMS.clear();
        ENTITIES.clear();
        nextEntityId = 1000;
    }

    // ---- Blocks --------------------------------------------------------------

    public static synchronized Block block(String id) {
        return BLOCKS.get(id);
    }

    public static synchronized Block defineBlock(BlockDefinition def, Logger log) {
        if (BLOCKS.containsKey(def.id())) {
            log.warn("Duplicate block id '" + def.id() + "' — skipping");
            return BLOCKS.get(def.id());
        }
        int numericId = com.minecraft.world.BlockRegistry.allocId();
        int tile = paintBlockTile(def.textureGenerator(), def.id());

        boolean cube = def.shape() == Block.Shape.CUBE;
        int dropId = def.drops() != null && def.drops().length > 0
                ? def.drops()[0].id() : numericId;
        Block block = new Block(numericId, prettify(def.id()),
                cube, true, false, false, tile, tile, tile, dropId);
        if (def.hardness() != 1.0f) {
            block.hardness(def.hardness());
        }
        if (def.lightEmission() > 0) {
            block.light(def.lightEmission());
        }
        if (def.tool() != ToolType.NONE) {
            block.tool(def.tool(), def.toolTier());
        }
        if (def.shape() != Block.Shape.CUBE) {
            block.shape(def.shape());
            if (noCollisionShape(def.shape())) {
                block.noCollision();
            }
        }
        com.minecraft.world.BlockRegistry.registerDynamic(block);
        BLOCKS.put(def.id(), block);
        log.info("Registered block '" + def.id() + "' as id " + numericId + " (tile " + tile + ")");
        return block;
    }

    // ---- Items ---------------------------------------------------------------

    public static synchronized Item item(String id) {
        return ITEMS.get(id);
    }

    public static synchronized Item defineItem(ItemDefinition def, Logger log) {
        if (ITEMS.containsKey(def.id())) {
            log.warn("Duplicate item id '" + def.id() + "' — skipping");
            return ITEMS.get(def.id());
        }
        int numericId = ItemRegistry.allocId();
        int tile = paintItemTile(def.spriteGenerator(), def.id());

        Item item;
        if (def.tool() != null) {
            ToolTier tier = mapTier(def.tool().tier());
            item = new Item(numericId, def.displayName(), tile, 1, def.tool().type(), tier);
            log.info("Tool '" + def.id() + "' mapped to tier " + tier
                    + " (custom speed/durability not yet wired)");
        } else {
            item = new Item(numericId, def.displayName(), tile, def.maxStackSize(), ToolType.NONE, null);
            if (def.armor() != null) {
                log.warn("Item '" + def.id() + "' armor component registered as inert"
                        + " (armor protection uses fixed materials)");
            }
        }
        ItemRegistry.registerDynamic(item);
        if (def.food() != null) {
            Foods.register(numericId, new Food(def.food().hunger(), def.food().saturation()));
        }
        ITEMS.put(def.id(), item);
        log.info("Registered item '" + def.id() + "' as id " + numericId + " (tile " + tile + ")");
        return item;
    }

    // ---- Entities ------------------------------------------------------------

    public static synchronized EntityType entity(String id) {
        return ENTITIES.get(id);
    }

    public static synchronized EntityType defineEntity(EntityDefinition def, Logger log) {
        if (ENTITIES.containsKey(def.id())) {
            log.warn("Duplicate entity id '" + def.id() + "' — skipping");
            return ENTITIES.get(def.id());
        }
        EntityType type = new EntityType(nextEntityId++, def);
        ENTITIES.put(def.id(), type);
        log.info("Registered entity '" + def.id() + "' as id " + type.numericId());
        return type;
    }

    // ---- Recipes -------------------------------------------------------------

    public static synchronized void addShaped(String[] rows, Map<Character, Integer> key, int outId, int outCount) {
        CraftingManager.addShaped(new CraftingManager.Result(outId, outCount), key, rows);
    }

    public static synchronized void addShapeless(int[] inputs, int outId, int outCount) {
        CraftingManager.addShapeless(new CraftingManager.Result(outId, outCount), inputs);
    }

    public static synchronized void addSmelting(int input, int outId, int ticks) {
        Smelting.addRecipe(input, outId, ticks);
    }

    // ---- Helpers -------------------------------------------------------------

    /** Allocates a tile and fills it from a block texture generator (px, slot). */
    private static int paintBlockTile(java.util.function.BiConsumer<int[], Integer> gen, String id) {
        int slot = TextureAtlas.allocTile();
        int[] px = new int[TextureAtlas.TILE_SIZE * TextureAtlas.TILE_SIZE];
        if (gen != null) {
            gen.accept(px, slot);
        } else {
            defaultTexture(px, id);
        }
        TextureAtlas.setTile(slot, px);
        return slot;
    }

    /** Allocates a tile and fills it from an item sprite generator. */
    private static int paintItemTile(java.util.function.Consumer<int[]> gen, String id) {
        int slot = TextureAtlas.allocTile();
        int[] px = new int[TextureAtlas.TILE_SIZE * TextureAtlas.TILE_SIZE];
        if (gen != null) {
            gen.accept(px);
        } else {
            defaultTexture(px, id);
        }
        TextureAtlas.setTile(slot, px);
        return slot;
    }

    /** A deterministic placeholder texture derived from the id's hash. */
    private static void defaultTexture(int[] px, String id) {
        int h = id.hashCode();
        int base = 0xFF000000 | (h & 0x00FFFFFF);
        int alt = 0xFF000000 | (~h & 0x00FFFFFF);
        int n = TextureAtlas.TILE_SIZE;
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                px[y * n + x] = ((x ^ y) & 4) == 0 ? base : alt;
            }
        }
    }

    private static boolean noCollisionShape(Block.Shape shape) {
        return switch (shape) {
            case FLAT, TORCH, CROP, LEVER, BUTTON -> true;
            default -> false;
        };
    }

    private static ToolTier mapTier(int tier) {
        ToolTier[] tiers = ToolTier.values();
        if (tier < 0) {
            return ToolTier.WOOD;
        }
        return tiers[Math.min(tier, tiers.length - 1)];
    }

    /** "my_mod:ruby_ore" -> "Ruby Ore". */
    static String prettify(String id) {
        String local = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        String[] parts = local.split("[_\\s]+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.length() == 0 ? id : sb.toString();
    }
}
