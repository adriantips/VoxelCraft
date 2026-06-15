package com.minecraft.client;

import com.minecraft.item.Inventory;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.render.FontTexture;
import com.minecraft.render.HudRenderer;

import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;

/**
 * The creative inventory: a tab bar of icon tabs above the panel (wrapped to
 * two rows so it never spills off-screen), a scrollable 9-column grid of
 * infinite items, a search field on the Search tab, and the player's own
 * inventory rows along the bottom.
 *
 * Interaction mirrors vanilla creative: left-click a grid item to pick a full
 * stack onto the cursor (right-click picks one); place it into your inventory
 * with another click; shift-click a grid item to send a stack straight to the
 * inventory. Shift-clicking an inventory slot discards it (the trash gesture);
 * a plain click moves/swaps with the cursor like the survival screen.
 */
public class CreativeScreen {

    private static final int CELL = 20;       // grid cell pitch
    private static final int TAB = 18;        // tab icon pitch
    private static final int TABS_PER_ROW = 6;
    private static final int PAD = 8;
    private static final int COLS = Inventory.HOTBAR_SIZE;
    private static final int VISIBLE_ROWS = 5;
    private static final int TITLE_H = 12;
    private static final int SEARCH_H = 14;
    private static final int GAP = 6;

    private boolean visible;
    private int tabIndex;
    private int scrollRow;
    private final StringBuilder query = new StringBuilder();
    private ItemStack cursor = ItemStack.empty();

    public boolean isVisible() {
        return visible;
    }

    public void open() {
        visible = true;
        scrollRow = 0;
    }

    public void close() {
        visible = false;
        // Creative items on the cursor are simply discarded on close.
        cursor = ItemStack.empty();
    }

    private String tab() {
        return CreativeInventory.TABS[tabIndex];
    }

    private boolean isSearch() {
        return "Search".equals(tab());
    }

    private int[] items() {
        return isSearch() ? CreativeInventory.search(query.toString())
                : CreativeInventory.forTab(tab());
    }

    /** Feeds typed text into the search box (Search tab only). */
    public void typed(String chars, int backspaces) {
        if (!isSearch()) {
            return;
        }
        boolean changed = false;
        for (int i = 0; i < backspaces && query.length() > 0; i++) {
            query.deleteCharAt(query.length() - 1);
            changed = true;
        }
        for (int i = 0; i < chars.length(); i++) {
            char c = chars.charAt(i);
            if (c >= 32 && c < 127 && query.length() < 24) {
                query.append(c);
                changed = true;
            }
        }
        // Only snap back to the top when the query actually changes; otherwise
        // the empty per-tick call would clobber the user's scroll position.
        if (changed) {
            scrollRow = 0;
        }
    }

    public void scroll(int amount) {
        int rows = totalRows();
        int max = Math.max(0, rows - VISIBLE_ROWS);
        scrollRow = Math.max(0, Math.min(max, scrollRow - amount));
    }

    private int totalRows() {
        return (items().length + COLS - 1) / COLS;
    }

    private static int tabRows() {
        return (CreativeInventory.TABS.length + TABS_PER_ROW - 1) / TABS_PER_ROW;
    }

    /** Handles a press in window coordinates. */
    public void mouseClick(int button, double mouseX, double mouseY,
                           int width, int height, Inventory inventory, boolean shift) {
        int s = HudRenderer.guiScale(width, height);
        int px = panelX(width, s);
        int py = panelY(height, s);

        // Tab strip (two wrapped rows above the panel).
        for (int t = 0; t < CreativeInventory.TABS.length; t++) {
            int[] r = tabRect(t, px, py, s);
            if (inside(mouseX, mouseY, r[0], r[1], TAB * s - s)) {
                tabIndex = t;
                scrollRow = 0;
                return;
            }
        }

        // Grid items.
        int gridTop = gridTop(py, s);
        int[] ids = items();
        int inner = CELL * s - s;
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                int index = (scrollRow + row) * COLS + col;
                if (index >= ids.length) {
                    continue;
                }
                int sx = px + (PAD + col * CELL) * s;
                int sy = gridTop + row * CELL * s;
                if (inside(mouseX, mouseY, sx, sy, inner)) {
                    pickFromGrid(ids[index], button, shift, inventory);
                    return;
                }
            }
        }

        // Player inventory rows.
        for (int slot = 0; slot < Inventory.SIZE; slot++) {
            int sx = invSlotX(slot, px, s);
            int sy = invSlotY(slot, py, s);
            if (inside(mouseX, mouseY, sx, sy, inner)) {
                clickInventory(slot, button, shift, inventory);
                return;
            }
        }

        // Clicking empty space while holding a stack discards it (trash).
        if (button == GLFW_MOUSE_BUTTON_LEFT && !cursor.isEmpty()) {
            cursor = ItemStack.empty();
        }
    }

    /** Grid press: grab a stack onto the cursor, or shift-send one to inventory. */
    private void pickFromGrid(int id, int button, boolean shift, Inventory inventory) {
        ItemStack full = new ItemStack(id, 1);
        int max = full.maxStack();
        if (shift) {
            inventory.add(id, max);
            return;
        }
        int count = button == GLFW_MOUSE_BUTTON_LEFT ? max : 1;
        cursor = new ItemStack(id, count);
    }

    /** Inventory-slot press with Beta-style cursor semantics, plus shift-trash. */
    private void clickInventory(int slot, int button, boolean shift, Inventory inventory) {
        if (shift) {
            inventory.set(slot, ItemStack.empty());
            return;
        }
        ItemStack inSlot = inventory.get(slot);
        if (button == GLFW_MOUSE_BUTTON_LEFT) {
            if (cursor.isEmpty()) {
                cursor = inSlot;
                inventory.set(slot, ItemStack.empty());
            } else if (inSlot.isEmpty()) {
                inventory.set(slot, cursor);
                cursor = ItemStack.empty();
            } else if (cursor.canStackWith(inSlot)) {
                int leftover = inSlot.grow(cursor.count());
                cursor.shrink(cursor.count() - leftover);
            } else {
                inventory.set(slot, cursor);
                cursor = inSlot;
            }
        } else { // right click
            if (cursor.isEmpty()) {
                if (!inSlot.isEmpty()) {
                    cursor = inSlot.split((inSlot.count() + 1) / 2);
                    if (inSlot.isEmpty()) {
                        inventory.set(slot, ItemStack.empty());
                    }
                }
            } else if (inSlot.isEmpty()) {
                inventory.set(slot, cursor.split(1));
            } else if (cursor.canStackWith(inSlot) && inSlot.count() < inSlot.maxStack()) {
                inSlot.grow(1);
                cursor.shrink(1);
            }
        }
    }

    public void render(HudRenderer hud, int width, int height,
                       Inventory inventory, double mouseX, double mouseY) {
        int s = HudRenderer.guiScale(width, height);
        int px = panelX(width, s);
        int py = panelY(height, s);
        int inner = CELL * s - s;

        hud.colorQuad(0, 0, width, height, 0, 0, 0, 0.55f);
        hud.colorQuad(px, py, panelWidth(s), panelHeight(s), 0.78f, 0.78f, 0.78f, 1f);

        // Tab strip with representative icons (two wrapped rows).
        for (int t = 0; t < CreativeInventory.TABS.length; t++) {
            int[] r = tabRect(t, px, py, s);
            int tx = r[0];
            int ty = r[1];
            boolean sel = t == tabIndex;
            hud.colorQuad(tx, ty, TAB * s - s, TAB * s,
                    sel ? 0.78f : 0.5f, sel ? 0.78f : 0.5f, sel ? 0.78f : 0.5f, 1f);
            int[] ids = CreativeInventory.forTab(CreativeInventory.TABS[t]);
            if (ids.length > 0) {
                hud.itemStack(new ItemStack(ids[0], 1), tx + s, ty + s, (TAB - 3) * s, s);
            } else {
                hud.text(CreativeInventory.TABS[t].substring(0, 1), tx + 6 * s, ty + 5 * s,
                        s, 0.2f, 0.2f, 0.2f, 1f);
            }
        }

        hud.text(tab(), px + PAD * s, py + (PAD - 2) * s, s, 0.25f, 0.25f, 0.25f, 1f);

        // Search field.
        if (isSearch()) {
            int fx = px + PAD * s;
            int fy = py + (TITLE_H) * s;
            hud.colorQuad(fx, fy, (COLS * CELL) * s, SEARCH_H * s, 0.2f, 0.2f, 0.2f, 1f);
            hud.text("Search: " + query + "_", fx + 2 * s, fy + 3 * s, s, 1f, 1f, 1f, 1f);
        }

        // Grid.
        int gridTop = gridTop(py, s);
        int[] ids = items();
        int hoverId = -1;
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                int index = (scrollRow + row) * COLS + col;
                int sx = px + (PAD + col * CELL) * s;
                int sy = gridTop + row * CELL * s;
                hud.colorQuad(sx, sy, inner, inner, 0.35f, 0.35f, 0.35f, 1f);
                if (index < ids.length) {
                    hud.itemStack(new ItemStack(ids[index], 1), sx, sy, inner, s);
                    if (inside(mouseX, mouseY, sx, sy, inner)) {
                        hud.colorQuad(sx, sy, inner, inner, 1f, 1f, 1f, 0.35f);
                        hoverId = ids[index];
                    }
                }
            }
        }

        // Scrollbar hint.
        int rows = totalRows();
        if (rows > VISIBLE_ROWS) {
            float frac = scrollRow / (float) (rows - VISIBLE_ROWS);
            int barX = px + (PAD + COLS * CELL) * s;
            int barH = VISIBLE_ROWS * CELL * s;
            hud.colorQuad(barX, gridTop, 3 * s, barH, 0.3f, 0.3f, 0.3f, 1f);
            hud.colorQuad(barX, gridTop + (int) (frac * (barH - 12 * s)), 3 * s, 12 * s,
                    0.9f, 0.9f, 0.9f, 1f);
        }

        // Player inventory (27 main + 9 hotbar).
        for (int slot = 0; slot < Inventory.SIZE; slot++) {
            int sx = invSlotX(slot, px, s);
            int sy = invSlotY(slot, py, s);
            hud.colorQuad(sx, sy, inner, inner, 0.35f, 0.35f, 0.35f, 1f);
            hud.itemStack(inventory.get(slot), sx, sy, inner, s);
            if (inside(mouseX, mouseY, sx, sy, inner) && !inventory.get(slot).isEmpty()) {
                hud.colorQuad(sx, sy, inner, inner, 1f, 1f, 1f, 0.35f);
                hoverId = inventory.get(slot).id();
            }
        }

        // Cursor stack rides the mouse; otherwise show a hover tooltip.
        if (!cursor.isEmpty()) {
            hud.itemStack(cursor, (float) mouseX - inner / 2f, (float) mouseY - inner / 2f, inner, s);
        } else if (hoverId >= 0) {
            String name = ItemRegistry.name(hoverId);
            float tx = (float) mouseX + 6 * s;
            float ty = (float) mouseY - 8 * s;
            hud.colorQuad(tx - 2 * s, ty - 2 * s,
                    FontTexture.textWidth(name) * s + 4 * s, FontTexture.GLYPH_HEIGHT * s + 3 * s,
                    0.1f, 0.05f, 0.25f, 0.9f);
            hud.text(name, tx, ty, s, 1f, 1f, 1f, 1f);
        }
    }

    private static boolean inside(double mx, double my, int x, int y, int size) {
        return mx >= x && mx < x + size && my >= y && my < y + size;
    }

    /** Top-left corner of tab {@code t}: {x, y}. Rows stack above the panel. */
    private int[] tabRect(int t, int px, int py, int s) {
        int row = t / TABS_PER_ROW;
        int col = t % TABS_PER_ROW;
        int rowH = (TAB + 1) * s;
        int tx = px + PAD * s + col * TAB * s;
        int ty = py - (tabRows() - row) * rowH;
        return new int[]{tx, ty};
    }

    private int gridTop(int py, int s) {
        int header = TITLE_H + (isSearch() ? SEARCH_H + 2 : 0);
        return py + (PAD + header) * s;
    }

    private static int panelWidth(int s) {
        return (COLS * CELL + 2 * PAD + 4) * s;
    }

    private int panelHeight(int s) {
        int header = TITLE_H + SEARCH_H + 2;
        return (PAD + header + VISIBLE_ROWS * CELL + GAP + 4 * CELL + PAD) * s;
    }

    private static int panelX(int width, int s) {
        return (width - panelWidth(s)) / 2;
    }

    private int panelY(int height, int s) {
        // Center the tab strip plus the panel together, and never let the tab
        // rows climb off the top of the screen.
        int tabsHeight = tabRows() * (TAB + 1) * s;
        int combined = panelHeight(s) + tabsHeight;
        int top = Math.max(2 * s, (height - combined) / 2);
        return top + tabsHeight;
    }

    private int invSlotX(int slot, int px, int s) {
        int col = slot % COLS;
        return px + (PAD + col * CELL) * s;
    }

    private int invSlotY(int slot, int py, int s) {
        int header = TITLE_H + SEARCH_H + 2;
        int gridBottom = PAD + header + VISIBLE_ROWS * CELL + GAP;
        if (slot < Inventory.HOTBAR_SIZE) {
            return py + (gridBottom + 3 * CELL + 2) * s;
        }
        int row = slot / COLS - 1;
        return py + (gridBottom + row * CELL) * s;
    }
}
