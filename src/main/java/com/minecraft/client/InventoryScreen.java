package com.minecraft.client;

import com.minecraft.entity.Player;
import com.minecraft.item.ClickType;
import com.minecraft.item.CraftingManager;
import com.minecraft.item.Inventory;
import com.minecraft.item.Item;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.item.SlotClicks;
import com.minecraft.render.FontTexture;
import com.minecraft.render.HudRenderer;

import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;

/**
 * The survival inventory screen and the crafting table screen: 27 main slots
 * over the 9 hotbar slots, plus a 2x2 (inventory) or 3x3 (crafting table)
 * craft grid with a result slot. A cursor-held stack moves by mouse clicks
 * with Beta-era semantics: left click picks/places/swaps whole stacks, right
 * click picks half or places one.
 */
public class InventoryScreen implements MultiplayerSession.InventoryView {

    private static final int SLOT = 20;       // GUI pixels per slot cell
    private static final int PAD = 8;         // panel padding
    private static final int TITLE_H = 12;    // title strip height
    private static final int GAP = 6;         // gap between sections
    private static final int ARROW_W = 16;    // craft arrow width
    private static final int BOOK_GAP = 4;    // gap between book panel and inventory
    private static final int BOOK_BTN = 16;   // book toggle button size (gui px)

    /** Encoded slot index for the craft result cell. */
    private static final int RESULT_SLOT = 99;
    private static final int CRAFT_BASE = Inventory.SIZE;
    /** First of the four worn-armor cells (helmet, chestplate, leggings, boots). */
    private static final int ARMOR_BASE = 80;

    private boolean visible;
    /** Craft grid edge length: 2 for the inventory, 3 at a crafting table. */
    private int gridSize = 2;
    private final ItemStack[] craft = new ItemStack[9];
    private ItemStack cursor = ItemStack.empty();
    private CraftingManager.Result result;

    /** Recipe book panel, toggled by the green book button. */
    private boolean recipeBookOpen;
    private final RecipeBook recipeBook = new RecipeBook();

    public InventoryScreen() {
        for (int i = 0; i < craft.length; i++) {
            craft[i] = ItemStack.empty();
        }
    }

    public boolean isVisible() {
        return visible;
    }

    /** Server-driven cursor (multiplayer reconcile). Part of {@link MultiplayerSession.InventoryView}. */
    @Override
    public void setCursor(ItemStack cursor) {
        this.cursor = cursor == null ? ItemStack.empty() : cursor;
    }

    public void open(boolean craftingTable) {
        visible = true;
        gridSize = craftingTable ? 3 : 2;
        recipeBook.clearSelection();
        recipeBook.markDirty();
        updateResult();
    }

    /** Feeds typed characters to the recipe book search when it is open. */
    public void typed(String chars, int backspaces) {
        if (recipeBookOpen) {
            recipeBook.typed(chars, backspaces);
        }
    }

    /** Scrolls the recipe book grid when it is open. */
    public void scroll(int amount) {
        if (recipeBookOpen) {
            recipeBook.scroll(amount);
        }
    }

    /**
     * Closes the screen, returning the cursor stack and craft grid contents
     * to the inventory. Items that no longer fit are lost (no dropped-item
     * entities yet).
     */
    public void close(Inventory inventory) {
        visible = false;
        returnStack(cursor, inventory);
        cursor = ItemStack.empty();
        for (int i = 0; i < craft.length; i++) {
            returnStack(craft[i], inventory);
            craft[i] = ItemStack.empty();
        }
        result = null;
        recipeBook.clearSelection();
    }

    private static void returnStack(ItemStack stack, Inventory inventory) {
        if (stack.isEmpty()) {
            return;
        }
        int leftover = inventory.add(stack);
        if (leftover > 0) {
            System.out.println("Inventory full: lost " + leftover + "x "
                    + ItemRegistry.name(stack.id()));
        }
    }

    /**
     * Handles a mouse press in window coordinates. In multiplayer ({@code
     * session} non-null) main-inventory clicks are mirrored to the server, which
     * echoes the authoritative result back through {@link #setCursor} and slot
     * updates.
     */
    public void mouseClick(int button, double mouseX, double mouseY,
                           int width, int height, Player player, MultiplayerSession session) {
        Inventory inventory = player.inventory;
        int s = HudRenderer.guiScale(width, height);
        int px = panelX(width, s);
        int py = panelY(height, s);
        // The green book button toggles the recipe panel.
        if (button == GLFW_MOUSE_BUTTON_LEFT && inBookButton(mouseX, mouseY, px, py, s)) {
            recipeBookOpen = !recipeBookOpen;
            recipeBook.markDirty();
            return;
        }
        if (recipeBookOpen) {
            int code = recipeBook.click(mouseX, mouseY, bookPanelX(width, s), py,
                    panelHeight(s), s, player, gridSize);
            if (code == -2) {
                return; // consumed by search/filter/selection
            }
            if (code >= 0) {
                autoFill(code, inventory); // activate: fill the grid from inventory
                return;
            }
            // code == -1: click was outside the book; fall through to the slots.
        }
        int slot = slotAt(mouseX, mouseY, width, height);
        if (slot < 0) {
            return;
        }
        if (slot == RESULT_SLOT) {
            takeResult();
            return;
        }
        // Armor cells: a client-local, type-validated swap. Not routed through
        // the shared SlotClicks engine, and not mirrored to the server yet
        // (multiplayer armor is client-local, like the craft grid).
        if (slot >= ARMOR_BASE && slot < ARMOR_BASE + Inventory.ARMOR_SLOTS) {
            clickArmor(slot - ARMOR_BASE, inventory);
            return;
        }
        // Shared engine: identical to the server's authoritative click logic.
        if (button == GLFW_MOUSE_BUTTON_LEFT || button == GLFW_MOUSE_BUTTON_RIGHT) {
            ItemStack cursorBefore = session != null ? cursor.copy() : null;
            cursor = SlotClicks.pickup(containerView(inventory), slot, button, cursor);
            // The main inventory is server-authoritative in multiplayer: send the
            // intent (with the pre-click cursor) so the server reproduces it and
            // reconciles. The craft grid stays client-local.
            if (session != null && slot >= 0 && slot < Inventory.SIZE) {
                session.sendSlotClick(0, slot, button, ClickType.PICKUP, cursorBefore);
            }
        }
        if (slot >= CRAFT_BASE) {
            updateResult();
        }
    }

    /** A {@link SlotClicks.Container} view spanning the inventory and craft cells. */
    private SlotClicks.Container containerView(Inventory inventory) {
        return new SlotClicks.Container() {
            @Override
            public int size() {
                return CRAFT_BASE + craft.length;
            }

            @Override
            public ItemStack get(int index) {
                return getSlot(index, inventory);
            }

            @Override
            public void set(int index, ItemStack stack) {
                setSlot(index, inventory, stack);
            }
        };
    }

    /**
     * Crafts once: moves the result onto the cursor (must be empty or
     * stack-compatible) and consumes one item from every grid cell.
     */
    private void takeResult() {
        if (result == null) {
            return;
        }
        if (cursor.isEmpty()) {
            cursor = new ItemStack(result.id(), result.count());
        } else if (cursor.id() == result.id() && cursor.damage() == 0
                && cursor.count() + result.count() <= cursor.maxStack()) {
            cursor.grow(result.count());
        } else {
            return;
        }
        for (int i = 0; i < gridSize * gridSize; i++) {
            if (!craft[i].isEmpty()) {
                craft[i].shrink(1);
                if (craft[i].isEmpty()) {
                    craft[i] = ItemStack.empty();
                }
            }
        }
        updateResult();
    }

    private void updateResult() {
        int cells = gridSize * gridSize;
        int[] grid = new int[cells];
        for (int i = 0; i < cells; i++) {
            grid[i] = craft[i].isEmpty() ? 0 : craft[i].id();
        }
        result = CraftingManager.match(grid, gridSize);
    }

    /**
     * Fills the craft grid for the chosen recipe from the player's main
     * inventory: one matching item per ingredient cell, skipping cells whose
     * ingredient cannot be found (a partial fill). Mirrors what a sequence of
     * single-item slot moves would do.
     */
    private void autoFill(int recipeId, Inventory inventory) {
        CraftingManager.RecipeEntry entry = CraftingManager.recipe(recipeId);
        if (entry == null) {
            return;
        }
        int[] layout = entry.layout(gridSize);
        for (int cell = 0; cell < gridSize * gridSize; cell++) {
            int id = layout[cell];
            if (id == 0 || (!craft[cell].isEmpty() && craft[cell].id() != id)) {
                continue;
            }
            int from = findIngredient(inventory, id);
            if (from < 0) {
                continue; // missing ingredient: leave the cell empty
            }
            inventory.get(from).shrink(1);
            if (inventory.get(from).isEmpty()) {
                inventory.set(from, ItemStack.empty());
            }
            if (craft[cell].isEmpty()) {
                craft[cell] = new ItemStack(id, 1);
            } else {
                craft[cell].grow(1);
            }
        }
        updateResult();
    }

    /** First main-inventory slot (9-35) holding an undamaged stack of {@code id}. */
    private static int findIngredient(Inventory inventory, int id) {
        for (int i = Inventory.HOTBAR_SIZE; i < Inventory.SIZE; i++) {
            ItemStack stack = inventory.get(i);
            if (!stack.isEmpty() && stack.id() == id && stack.damage() == 0) {
                return i;
            }
        }
        return -1;
    }

    // ---- recipe book button ---------------------------------------------

    private int bookButtonX(int px, int s) {
        return craftGroupX(px, s) - (BOOK_BTN + 4) * s;
    }

    private int bookButtonY(int py, int s) {
        int gridHeight = gridSize * SLOT * s;
        return py + (PAD + TITLE_H) * s + (gridHeight - BOOK_BTN * s) / 2;
    }

    private boolean inBookButton(double mouseX, double mouseY, int px, int py, int s) {
        int bx = bookButtonX(px, s);
        int by = bookButtonY(py, s);
        int size = BOOK_BTN * s;
        return mouseX >= bx && mouseX < bx + size && mouseY >= by && mouseY < by + size;
    }

    /** Draws the green book toggle button (procedural cover + pages). */
    private void drawBookButton(HudRenderer hud, int px, int py, int s) {
        int bx = bookButtonX(px, s);
        int by = bookButtonY(py, s);
        int size = BOOK_BTN * s;
        hud.colorQuad(bx, by, size, size, 0.16f, 0.45f, 0.16f, 1f);          // green cover
        hud.colorQuad(bx + 2 * s, by + 2 * s, 2 * s, size - 4 * s, 0.1f, 0.3f, 0.1f, 1f); // spine
        hud.colorQuad(bx + (BOOK_BTN / 2) * s, by + 2 * s, (BOOK_BTN / 2 - 2) * s,
                size - 4 * s, 0.95f, 0.95f, 0.88f, 1f);                       // pages
        if (recipeBookOpen) {
            hud.colorQuad(bx, by, size, size, 1f, 1f, 0.6f, 0.25f);          // active glow
        }
    }

    /**
     * Picks up or equips an armor piece. An empty cursor lifts the worn piece;
     * a cursor holding the right armor type for this slot equips it (swapping in
     * whatever was worn). Wrong items are rejected so the slot only ever holds
     * matching armor.
     */
    private void clickArmor(int index, Inventory inventory) {
        ItemStack worn = inventory.getArmor(index);
        if (cursor.isEmpty()) {
            if (!worn.isEmpty()) {
                cursor = worn;
                inventory.setArmor(index, ItemStack.empty());
            }
            return;
        }
        Item item = ItemRegistry.get(cursor.id());
        if (item != null && item.isArmor() && item.armorType.ordinal() == index) {
            inventory.setArmor(index, cursor);
            cursor = worn;
        }
    }

    private ItemStack getSlot(int slot, Inventory inventory) {
        if (slot >= ARMOR_BASE && slot < ARMOR_BASE + Inventory.ARMOR_SLOTS) {
            return inventory.getArmor(slot - ARMOR_BASE);
        }
        if (slot >= CRAFT_BASE) {
            return craft[slot - CRAFT_BASE];
        }
        return inventory.get(slot);
    }

    private void setSlot(int slot, Inventory inventory, ItemStack stack) {
        ItemStack value = stack == null ? ItemStack.empty() : stack;
        if (slot >= CRAFT_BASE) {
            craft[slot - CRAFT_BASE] = value;
        } else {
            inventory.set(slot, value);
        }
    }

    public void render(HudRenderer hud, int width, int height,
                       Player player, double mouseX, double mouseY) {
        Inventory inventory = player.inventory;
        int s = HudRenderer.guiScale(width, height);
        int px = panelX(width, s);
        int py = panelY(height, s);

        // Dim the world, then (when open) the book panel, then the inventory.
        hud.colorQuad(0, 0, width, height, 0, 0, 0, 0.55f);
        if (recipeBookOpen) {
            recipeBook.render(hud, bookPanelX(width, s), py, panelHeight(s), s,
                    player, gridSize, mouseX, mouseY);
        }
        hud.colorQuad(px, py, panelWidth(s), panelHeight(s), 0.78f, 0.78f, 0.78f, 1f);
        hud.text(gridSize == 3 ? "Crafting" : "Inventory",
                px + PAD * s, py + (PAD - 2) * s, s, 0.25f, 0.25f, 0.25f, 1f);
        drawBookButton(hud, px, py, s);

        int hovered = slotAt(mouseX, mouseY, width, height);
        int inner = SLOT * s - s;
        for (int slot = 0; slot < CRAFT_BASE + gridSize * gridSize; slot++) {
            int sx = slotX(slot, px, s);
            int sy = slotY(slot, py, s);
            hud.colorQuad(sx, sy, inner, inner, 0.35f, 0.35f, 0.35f, 1f);
            hud.itemStack(getSlot(slot, inventory), sx, sy, inner, s);
            if (slot == hovered) {
                hud.colorQuad(sx, sy, inner, inner, 1f, 1f, 1f, 0.35f);
            }
        }
        // Worn-armor column on the left (player inventory only).
        if (armorVisible()) {
            for (int i = 0; i < Inventory.ARMOR_SLOTS; i++) {
                int slot = ARMOR_BASE + i;
                int sx = slotX(slot, px, s);
                int sy = slotY(slot, py, s);
                hud.colorQuad(sx, sy, inner, inner, 0.30f, 0.30f, 0.34f, 1f);
                hud.itemStack(getSlot(slot, inventory), sx, sy, inner, s);
                if (slot == hovered) {
                    hud.colorQuad(sx, sy, inner, inner, 1f, 1f, 1f, 0.35f);
                }
            }
        }
        // Translucent ghost of the selected recipe in the empty craft cells.
        if (recipeBookOpen && recipeBook.selectedRecipe() >= 0) {
            int[] ghost = recipeBook.ghostLayout(gridSize);
            if (ghost != null) {
                for (int cell = 0; cell < gridSize * gridSize; cell++) {
                    if (ghost[cell] == 0 || !craft[cell].isEmpty()) {
                        continue;
                    }
                    int sx = slotX(CRAFT_BASE + cell, px, s);
                    int sy = slotY(CRAFT_BASE + cell, py, s);
                    hud.itemStack(new ItemStack(ghost[cell], 1), sx, sy, inner, s);
                    hud.colorQuad(sx, sy, inner, inner, 0.35f, 0.35f, 0.35f, 0.55f);
                }
            }
        }

        // Arrow and result slot.
        int rx = resultX(px, s);
        int ry = resultY(py, s);
        hud.text("->", rx - (ARROW_W - 2) * s, ry + (SLOT / 2 - 4) * s, s, 0.3f, 0.3f, 0.3f, 1f);
        hud.colorQuad(rx, ry, inner, inner, 0.45f, 0.42f, 0.35f, 1f);
        if (result != null) {
            hud.itemStack(new ItemStack(result.id(), result.count()), rx, ry, inner, s);
        }
        if (hovered == RESULT_SLOT) {
            hud.colorQuad(rx, ry, inner, inner, 1f, 1f, 1f, 0.35f);
        }

        // Cursor stack rides the mouse, centered; otherwise a hover tooltip.
        if (!cursor.isEmpty()) {
            hud.itemStack(cursor, (float) mouseX - inner / 2f, (float) mouseY - inner / 2f, inner, s);
        } else if (hovered >= 0) {
            ItemStack under = hovered == RESULT_SLOT
                    ? (result == null ? ItemStack.empty() : new ItemStack(result.id(), result.count()))
                    : getSlot(hovered, inventory);
            if (!under.isEmpty()) {
                String name = ItemRegistry.name(under.id());
                float tx = (float) mouseX + 6 * s;
                float ty = (float) mouseY - 8 * s;
                hud.colorQuad(tx - 2 * s, ty - 2 * s,
                        FontTexture.textWidth(name) * s + 4 * s, FontTexture.GLYPH_HEIGHT * s + 3 * s,
                        0.1f, 0.05f, 0.25f, 0.9f);
                hud.text(name, tx, ty, s, 1f, 1f, 1f, 1f);
            }
        }
    }

    /** Slot index under the mouse, RESULT_SLOT for the result cell, or -1. */
    public int slotAt(double mouseX, double mouseY, int width, int height) {
        int s = HudRenderer.guiScale(width, height);
        int px = panelX(width, s);
        int py = panelY(height, s);
        int inner = SLOT * s - s;
        for (int slot = 0; slot < CRAFT_BASE + gridSize * gridSize; slot++) {
            int sx = slotX(slot, px, s);
            int sy = slotY(slot, py, s);
            if (mouseX >= sx && mouseX < sx + inner && mouseY >= sy && mouseY < sy + inner) {
                return slot;
            }
        }
        if (armorVisible()) {
            for (int i = 0; i < Inventory.ARMOR_SLOTS; i++) {
                int slot = ARMOR_BASE + i;
                int sx = slotX(slot, px, s);
                int sy = slotY(slot, py, s);
                if (mouseX >= sx && mouseX < sx + inner && mouseY >= sy && mouseY < sy + inner) {
                    return slot;
                }
            }
        }
        int rx = resultX(px, s);
        int ry = resultY(py, s);
        if (mouseX >= rx && mouseX < rx + inner && mouseY >= ry && mouseY < ry + inner) {
            return RESULT_SLOT;
        }
        return -1;
    }

    /** Armor slots show only in the player inventory, not at a crafting table. */
    private boolean armorVisible() {
        return gridSize == 2;
    }

    /** Top-section row count: tall enough for both the craft grid and armor column. */
    private int topRows() {
        return Math.max(gridSize, armorVisible() ? Inventory.ARMOR_SLOTS : 0);
    }

    private static int panelWidth(int s) {
        return (Inventory.HOTBAR_SIZE * SLOT + 2 * PAD) * s;
    }

    private int panelHeight(int s) {
        return (TITLE_H + topRows() * SLOT + GAP + 4 * SLOT + GAP + 2 * PAD) * s;
    }

    private int panelX(int width, int s) {
        int invW = panelWidth(s);
        if (!recipeBookOpen) {
            return (width - invW) / 2;
        }
        // Centre the book + inventory group together; inventory sits to the right.
        int bookW = recipeBook.guiWidth() * s + BOOK_GAP * s;
        return (width - (invW + bookW)) / 2 + bookW;
    }

    /** Left edge of the recipe book panel (device px); only valid when open. */
    private int bookPanelX(int width, int s) {
        int invW = panelWidth(s);
        int bookW = recipeBook.guiWidth() * s + BOOK_GAP * s;
        return (width - (invW + bookW)) / 2;
    }

    private int panelY(int height, int s) {
        return (height - panelHeight(s)) / 2;
    }

    /** Left edge of the craft grid + arrow + result group, centered. */
    private int craftGroupX(int px, int s) {
        int group = gridSize * SLOT + ARROW_W + SLOT;
        return px + (Inventory.HOTBAR_SIZE * SLOT + 2 * PAD - group) / 2 * s;
    }

    private int resultX(int px, int s) {
        return craftGroupX(px, s) + (gridSize * SLOT + ARROW_W) * s;
    }

    private int resultY(int py, int s) {
        return py + (PAD + TITLE_H + (gridSize - 1) * SLOT / 2) * s;
    }

    private int slotX(int slot, int px, int s) {
        if (slot >= ARMOR_BASE && slot < ARMOR_BASE + Inventory.ARMOR_SLOTS) {
            return px + PAD * s; // far-left column
        }
        if (slot >= CRAFT_BASE) {
            int col = (slot - CRAFT_BASE) % gridSize;
            return craftGroupX(px, s) + col * SLOT * s;
        }
        int col = slot % Inventory.HOTBAR_SIZE;
        return px + (PAD + col * SLOT) * s;
    }

    private int slotY(int slot, int py, int s) {
        if (slot >= ARMOR_BASE && slot < ARMOR_BASE + Inventory.ARMOR_SLOTS) {
            int row = slot - ARMOR_BASE;
            return py + (PAD + TITLE_H + row * SLOT) * s;
        }
        if (slot >= CRAFT_BASE) {
            int row = (slot - CRAFT_BASE) / gridSize;
            return py + (PAD + TITLE_H + row * SLOT) * s;
        }
        int craftBottom = PAD + TITLE_H + topRows() * SLOT + GAP;
        if (slot < Inventory.HOTBAR_SIZE) {
            return py + (craftBottom + 3 * SLOT + GAP) * s;
        }
        int row = slot / Inventory.HOTBAR_SIZE - 1;
        return py + (craftBottom + row * SLOT) * s;
    }
}
