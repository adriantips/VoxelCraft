package com.minecraft.creator.ui;

import com.minecraft.creator.Theme;

import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;

/**
 * Built-in Mod API reference: a scrollable HTML page rendered by a read-only
 * {@link JEditorPane}, shown as an editor tab from Help → Mod API Reference.
 */
public final class ApiReferencePanel extends JPanel {

    public ApiReferencePanel() {
        super(new BorderLayout());
        setBackground(Theme.BACKGROUND);
        JEditorPane pane = new JEditorPane();
        pane.setEditable(false);
        pane.setContentType("text/html");
        pane.setText(HTML);
        pane.setCaretPosition(0);
        pane.setBackground(Theme.BACKGROUND);
        add(new JScrollPane(pane), BorderLayout.CENTER);
    }

    private static final String HTML = """
            <html><head><style>
              body { background:#1e1e1e; color:#d4d4d4; font-family:sans-serif; margin:16px; }
              h1 { color:#569cd6; } h2 { color:#4ec9b0; margin-top:20px; }
              code, pre { color:#ce9178; font-family:monospace; }
              pre { background:#252526; padding:8px; }
              .k { color:#569cd6; }
            </style></head><body>
            <h1>Minecraft Mod API</h1>
            <p>Every mod implements <code>com.minecraft.mod.ModEntry</code> and is wired up
            through a <code>ModContext</code> passed to <code>onLoad</code>.</p>

            <h2>ModEntry</h2>
            <pre>public class MyMod implements ModEntry {
              public String getId()      { return "my_mod"; }
              public String getName()    { return "My Mod"; }
              public String getVersion() { return "1.0.0"; }
              public void onLoad(ModContext ctx) { /* register here */ }
              public void onUnload() { }
            }</pre>

            <h2>ModContext</h2>
            <p><code>blocks()</code>, <code>items()</code>, <code>recipes()</code>,
            <code>entities()</code>, <code>events()</code>, <code>world()</code>
            (null during onLoad), <code>logger()</code>.</p>

            <h2>Blocks</h2>
            <pre>ctx.blocks().register(BlockDefinition.builder()
                .id("my_mod:ruby_ore")
                .hardness(3.0f)
                .resistance(3.0f)
                .lightEmission(4)
                .shape(Block.Shape.CUBE)
                .tool(ToolType.PICKAXE, 1)
                .textureGenerator((px, slot) -> { /* 16x16 ARGB */ })
                .build());</pre>

            <h2>Items</h2>
            <pre>ctx.items().register(ItemDefinition.builder()
                .id("my_mod:ruby")
                .displayName("Ruby")
                .maxStackSize(64)
                .spriteGenerator(px -> { /* 16x16 ARGB */ })
                .foodComponent(4, 0.3f)             // optional
                .toolComponent(ToolType.PICKAXE, 2, 6f, 250)  // optional
                .armorComponent(ArmorSlot.HELMET, 2)          // optional
                .build());</pre>

            <h2>Recipes</h2>
            <pre>ctx.recipes().addShaped("RR\\nRR", Map.of('R', ruby), new ItemStack(block, 1));
            ctx.recipes().addShapeless(List.of(ruby, ruby), new ItemStack(out, 1));
            ctx.recipes().addSmelting(ore, new ItemStack(ruby, 1), 200);</pre>

            <h2>Entities</h2>
            <pre>ctx.entities().register(EntityDefinition.builder()
                .id("my_mod:golem_boss")
                .health(200f)
                .speed(0.3f)
                .ai((e, world) -> { /* per-tick AI */ })
                .build());</pre>

            <h2>Events</h2>
            <p>Subscribe with <code>ctx.events().on(EventType.X, e -&gt; { ... })</code>.
            Types: <code>BLOCK_BREAK</code>, <code>PLAYER_TICK</code>, <code>ITEM_USE</code>,
            <code>MOB_DEATH</code>, <code>CHAT_COMMAND</code>, <code>WORLD_LOAD</code>,
            <code>CHUNK_POPULATE</code>. Cancellable events expose
            <code>setCancelled(boolean)</code>.</p>

            <h2>Logging</h2>
            <pre>ctx.logger().info("hi");
            ctx.logger().warn("careful");
            ctx.logger().error("boom", throwable);</pre>
            <p>Output is prefixed with <code>[mod_id]</code> and routed to this IDE's console.</p>

            <h2>Lifecycle</h2>
            <p>At startup the game scans <code>mods/</code>, reads each jar's
            <code>META-INF/mod.json</code> for <code>entryClass</code>, and calls
            <code>onLoad</code>. Press <b>Hot Reload</b> in the emulator to unload, recompile
            and reload without restarting the world.</p>
            </body></html>
            """;
}
