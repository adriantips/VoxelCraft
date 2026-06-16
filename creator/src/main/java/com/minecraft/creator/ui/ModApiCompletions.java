package com.minecraft.creator.ui;

import org.fife.ui.autocomplete.BasicCompletion;
import org.fife.ui.autocomplete.CompletionProvider;
import org.fife.ui.autocomplete.DefaultCompletionProvider;
import org.fife.ui.autocomplete.ShorthandCompletion;

/**
 * A hardcoded {@link CompletionProvider} for the mod API: ModContext accessors,
 * event types, and the Block/Item definition builder chains. No LSP needed.
 */
public final class ModApiCompletions {

    private ModApiCompletions() {
    }

    public static CompletionProvider create() {
        DefaultCompletionProvider p = new DefaultCompletionProvider();

        // ModContext gateway.
        add(p, "ctx.blocks()", "BlockRegistry — register modded blocks");
        add(p, "ctx.items()", "ItemRegistry — register modded items");
        add(p, "ctx.recipes()", "RecipeRegistry — add crafting/smelting recipes");
        add(p, "ctx.entities()", "EntityRegistry — register modded entities");
        add(p, "ctx.events()", "EventBus — subscribe to gameplay events");
        add(p, "ctx.world()", "WorldAccessor — live world (null during onLoad)");
        add(p, "ctx.logger()", "Logger — routes to the console");

        // Logger.
        add(p, "ctx.logger().info(\"\")", "Log an info line");
        add(p, "ctx.logger().warn(\"\")", "Log a warning");
        add(p, "ctx.logger().error(\"\", t)", "Log an error with a throwable");

        // Event types.
        for (String e : new String[]{"BLOCK_BREAK", "PLAYER_TICK", "ITEM_USE", "MOB_DEATH",
                "CHAT_COMMAND", "WORLD_LOAD", "CHUNK_POPULATE"}) {
            add(p, "EventType." + e, "Event type " + e);
        }

        // BlockDefinition builder chain.
        shorthand(p, "blockdef", "BlockDefinition.builder()\n    .id(\"my_mod:my_block\")\n"
                + "    .hardness(2.0f)\n    .tool(ToolType.PICKAXE, 1)\n    .build()");
        for (String m : new String[]{"id(\"\")", "hardness(1.0f)", "resistance(1.0f)",
                "lightEmission(0)", "shape(Block.Shape.CUBE)", "textureGenerator((px, slot) -> {})",
                "drops()", "tool(ToolType.PICKAXE, 1)", "build()"}) {
            add(p, "." + m, "BlockDefinition.Builder." + m);
        }

        // ItemDefinition builder chain.
        shorthand(p, "itemdef", "ItemDefinition.builder()\n    .id(\"my_mod:my_item\")\n"
                + "    .displayName(\"My Item\")\n    .maxStackSize(64)\n    .build()");
        for (String m : new String[]{"displayName(\"\")", "maxStackSize(64)",
                "spriteGenerator(px -> {})", "foodComponent(4, 0.3f)",
                "toolComponent(ToolType.PICKAXE, 2, 6f, 250)", "armorComponent(ArmorSlot.HELMET, 2)"}) {
            add(p, "." + m, "ItemDefinition.Builder." + m);
        }

        return p;
    }

    private static void add(DefaultCompletionProvider p, String text, String summary) {
        p.addCompletion(new BasicCompletion(p, text, summary));
    }

    private static void shorthand(DefaultCompletionProvider p, String input, String replacement) {
        p.addCompletion(new ShorthandCompletion(p, input, replacement, "snippet: " + input));
    }
}
