package com.minecraft.mod;

import com.minecraft.item.CraftingManager;
import com.minecraft.item.Foods;
import com.minecraft.item.Item;
import com.minecraft.item.ItemStack;
import com.minecraft.item.ToolType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless exercise of the mod API: registration of blocks/items/recipes, the
 * event bus, and registry teardown. No GL — atlas tiles are just stored.
 */
class ModApiTest {

    /** A small mod that registers a block, an edible item, a recipe, and events. */
    static final class RubyMod implements ModEntry {
        com.minecraft.block.Block oreBlock;
        Item rubyItem;
        final AtomicInteger ticks = new AtomicInteger();
        final AtomicInteger breaks = new AtomicInteger();

        @Override
        public String getId() {
            return "ruby_mod";
        }

        @Override
        public String getName() {
            return "Ruby Mod";
        }

        @Override
        public String getVersion() {
            return "1.2.3";
        }

        @Override
        public void onLoad(ModContext ctx) {
            oreBlock = ctx.blocks().register(BlockDefinition.builder()
                    .id("ruby_mod:ruby_ore")
                    .hardness(3.0f)
                    .lightEmission(7)
                    .tool(ToolType.PICKAXE, 2)
                    .build());
            rubyItem = ctx.items().register(ItemDefinition.builder()
                    .id("ruby_mod:ruby")
                    .displayName("Ruby")
                    .foodComponent(4, 0.3f)
                    .build());
            ctx.recipes().addShaped("RR\nRR", Map.of('R', rubyItem),
                    new ItemStack(oreBlock.id, 1));
            ctx.events().on(EventType.PLAYER_TICK, (PlayerTickEvent e) -> ticks.incrementAndGet());
            ctx.events().on(EventType.BLOCK_BREAK, (BlockBreakEvent e) -> {
                breaks.incrementAndGet();
                if (e.blockId == oreBlock.id) {
                    e.setCancelled(true);
                }
            });
        }

        @Override
        public void onUnload() {
        }
    }

    private RubyMod mod;

    @BeforeEach
    void setUp() {
        ModRegistries.captureBaseline();
        mod = new RubyMod();
        mod.onLoad(new ModContextImpl(mod.getId(), mod));
    }

    @AfterEach
    void tearDown() {
        ModEvents.clear();
        ModLoader.unloadAll();
    }

    @Test
    void registersBlockIntoGameRegistry() {
        assertNotNull(mod.oreBlock);
        assertEquals("Ruby Ore", mod.oreBlock.name);
        assertEquals(7, mod.oreBlock.lightEmission);
        assertSame(mod.oreBlock, com.minecraft.world.BlockRegistry.get(mod.oreBlock.id));
    }

    @Test
    void registersItemAndFood() {
        assertNotNull(mod.rubyItem);
        assertEquals("Ruby", mod.rubyItem.name);
        assertTrue(mod.rubyItem.id >= 256);
        assertSame(mod.rubyItem, com.minecraft.item.ItemRegistry.get(mod.rubyItem.id));
        assertNotNull(Foods.get(mod.rubyItem.id));
        assertEquals(4, Foods.get(mod.rubyItem.id).hungerRestored());
    }

    @Test
    void shapedRecipeMatches() {
        int r = mod.rubyItem.id;
        int[] grid = {r, r, r, r};
        CraftingManager.Result result = CraftingManager.match(grid, 2);
        assertNotNull(result);
        assertEquals(mod.oreBlock.id, result.id());
    }

    @Test
    void playerTickEventFires() {
        ModEvents.postPlayerTick(null);
        ModEvents.postPlayerTick(null);
        assertEquals(2, mod.ticks.get());
    }

    @Test
    void blockBreakEventCanCancel() {
        boolean cancelled = ModEvents.postBlockBreak(null, 0, 0, 0, mod.oreBlock.id);
        assertTrue(cancelled);
        boolean notCancelled = ModEvents.postBlockBreak(null, 0, 0, 0, 1 /* stone */);
        assertFalse(notCancelled);
        assertEquals(2, mod.breaks.get());
    }

    @Test
    void byIdLookupWorks() {
        BlockRegistry blocks = new ModBlockRegistryImpl(new ConsoleLogger("t"));
        assertSame(mod.oreBlock, blocks.byId("ruby_mod:ruby_ore"));
    }

    @Test
    void resetRevertsAllRegistrations() {
        int blockId = mod.oreBlock.id;
        int itemId = mod.rubyItem.id;
        int recipesBefore = CraftingManager.recipeCount();
        ModLoader.unloadAll(); // calls ModRegistries.reset()
        assertSame(com.minecraft.world.BlockRegistry.AIR_BLOCK,
                com.minecraft.world.BlockRegistry.get(blockId));
        assertNull(com.minecraft.item.ItemRegistry.get(itemId));
        assertNull(Foods.get(itemId));
        assertTrue(CraftingManager.recipeCount() < recipesBefore);
    }

    @Test
    void duplicateIdIsSkipped() {
        Logger log = new ConsoleLogger("dup");
        com.minecraft.block.Block again = ModRegistries.defineBlock(BlockDefinition.builder()
                .id("ruby_mod:ruby_ore").build(), log);
        assertSame(mod.oreBlock, again);
    }

    @Test
    void prettifyNamesIds() {
        assertEquals("Ruby Ore", ModRegistries.prettify("my_mod:ruby_ore"));
        assertEquals("Sword", ModRegistries.prettify("sword"));
    }

    @Test
    void jsonFieldAndArrayParsing() {
        String json = "{ \"entryClass\": \"com.x.Y\", \"dependencies\": [\"a\", \"b\"] }";
        assertEquals("com.x.Y", ModLoader.stringField(json, "entryClass"));
        assertEquals(List.of("a", "b"), ModLoader.stringArray(json, "dependencies"));
        assertNull(ModLoader.stringField(json, "missing"));
        assertTrue(ModLoader.stringArray(json, "missing").isEmpty());
    }
}
