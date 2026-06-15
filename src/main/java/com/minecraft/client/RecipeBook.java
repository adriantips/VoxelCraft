package com.minecraft.client;

import com.minecraft.entity.Player;
import com.minecraft.item.CraftingManager;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.render.HudRenderer;

import java.util.ArrayList;
import java.util.List;

/**
 * The recipe book panel: a search bar, All/Craftable filter toggles and a
 * scrollable 4-column grid of result icons, drawn to the left of the inventory
 * GUI. Shows only recipes the player has unlocked (all of them once everything
 * is unlocked or in Creative), filtered to the 2x2-craftable subset when opened
 * from the player inventory. Clicking a recipe selects it (ghosting it into the
 * craft grid); clicking the selection again asks the host screen to auto-fill.
 */
public class RecipeBook {

    /** Result-name filter modes shown as the two toggle buttons. */
    public enum Filter { ALL, CRAFTABLE }

    // Panel metrics in GUI pixels (multiplied by the gui scale on screen).
    private static final int PAD = 6;
    private static final int SLOT = 20;
    private static final int COLS = 4;
    private static final int SEARCH_H = 14;
    private static final int FILTER_H = 14;
    private static final int GAP = 3;

    private String search = "";
    private Filter filter = Filter.ALL;
    private int scrollRow;
    private int selected = -1;
    private boolean dirty = true;
    private final List<CraftingManager.RecipeEntry> visible = new ArrayList<>();

    /** Panel width in GUI pixels (before the gui scale is applied). */
    public int guiWidth() {
        return COLS * SLOT + 2 * PAD;
    }

    public int selectedRecipe() {
        return selected;
    }

    /** Clears the per-open transient state but keeps search/filter preferences. */
    public void clearSelection() {
        selected = -1;
    }

    public void markDirty() {
        dirty = true;
    }

    /** Ghost layout of the selected recipe for the host grid, or null if none. */
    public int[] ghostLayout(int gridSize) {
        CraftingManager.RecipeEntry entry = CraftingManager.recipe(selected);
        return entry == null ? null : entry.layout(gridSize);
    }

    public void typed(String chars, int backspaces) {
        if (chars == null) {
            chars = "";
        }
        String before = search;
        StringBuilder sb = new StringBuilder(search);
        for (int i = 0; i < backspaces && sb.length() > 0; i++) {
            sb.deleteCharAt(sb.length() - 1);
        }
        for (int i = 0; i < chars.length(); i++) {
            char c = chars.charAt(i);
            if (c >= ' ') {
                sb.append(c);
            }
        }
        search = sb.toString();
        if (!search.equals(before)) {
            dirty = true;
            scrollRow = 0; // reset scroll only on a real query change
        }
    }

    public void scroll(int amount) {
        if (amount != 0) {
            scrollRow = Math.max(0, scrollRow - amount);
        }
    }

    /** Rebuilds the filtered list when search/filter/visibility changed. */
    private void recompute(Player player, int gridSize) {
        if (!dirty) {
            return;
        }
        dirty = false;
        visible.clear();
        boolean everythingUnlocked =
                player.unlockedRecipes().size() >= CraftingManager.recipeCount();
        String query = search.toLowerCase();
        for (CraftingManager.RecipeEntry entry : CraftingManager.recipes()) {
            if (gridSize == 2 && !entry.fitsIn2x2()) {
                continue;
            }
            if (!everythingUnlocked && !player.isRecipeUnlocked(entry.id)) {
                continue;
            }
            if (filter == Filter.CRAFTABLE && !CraftingManager.canCraft(entry, player.inventory)) {
                continue;
            }
            if (!query.isEmpty()
                    && !ItemRegistry.name(entry.result.id()).toLowerCase().contains(query)) {
                continue;
            }
            visible.add(entry);
        }
        int maxRow = Math.max(0, (visible.size() + COLS - 1) / COLS - 1);
        scrollRow = Math.min(scrollRow, maxRow);
    }

    // ---- rendering ------------------------------------------------------

    public void render(HudRenderer hud, int ox, int oy, int heightPx, int s,
                       Player player, int gridSize, double mouseX, double mouseY) {
        recompute(player, gridSize);
        int w = guiWidth() * s;
        hud.colorQuad(ox, oy, w, heightPx, 0.72f, 0.72f, 0.72f, 1f);

        int fieldX = ox + PAD * s;
        int searchY = oy + PAD * s;
        int fieldW = w - 2 * PAD * s;
        hud.colorQuad(fieldX, searchY, fieldW, SEARCH_H * s, 0.2f, 0.2f, 0.2f, 1f);
        String shown = search.isEmpty() ? "Search..." : search;
        float tint = search.isEmpty() ? 0.55f : 1f;
        hud.text(shown, fieldX + 2 * s, searchY + 3 * s, s, tint, tint, tint, 1f);

        int filterY = searchY + SEARCH_H * s + GAP * s;
        int filterW = (fieldW - GAP * s) / 2;
        drawFilter(hud, fieldX, filterY, filterW, "All", filter == Filter.ALL, s);
        drawFilter(hud, fieldX + filterW + GAP * s, filterY, filterW, "Craft",
                filter == Filter.CRAFTABLE, s);

        int gridTop = filterY + FILTER_H * s + GAP * s;
        int rows = gridRows(oy, heightPx, gridTop, s);
        int inner = SLOT * s - 2 * s;
        int hoveredIdx = cellAt(mouseX, mouseY, ox, gridTop, rows, s);
        for (int i = 0; i < rows * COLS; i++) {
            int idx = scrollRow * COLS + i;
            if (idx >= visible.size()) {
                break;
            }
            CraftingManager.RecipeEntry entry = visible.get(idx);
            int cx = ox + PAD * s + (i % COLS) * SLOT * s;
            int cy = gridTop + (i / COLS) * SLOT * s;
            hud.colorQuad(cx, cy, inner, inner, 0.4f, 0.4f, 0.4f, 1f);
            hud.itemStack(new ItemStack(entry.result.id(), entry.result.count()), cx, cy, inner, s);
            if (entry.id == selected) {
                hud.colorQuad(cx, cy, inner, inner, 0.3f, 0.9f, 0.3f, 0.4f);
            } else if (i == hoveredIdx) {
                hud.colorQuad(cx, cy, inner, inner, 1f, 1f, 1f, 0.3f);
            }
        }
        if (visible.size() > rows * COLS) {
            hud.text("v", ox + (guiWidth() / 2) * s, oy + heightPx - 8 * s, s, 0.3f, 0.3f, 0.3f, 1f);
        }
    }

    private void drawFilter(HudRenderer hud, int x, int y, int wPx, String label,
                            boolean active, int s) {
        hud.colorQuad(x, y, wPx, FILTER_H * s,
                active ? 0.45f : 0.3f, active ? 0.55f : 0.3f, active ? 0.45f : 0.3f, 1f);
        hud.text(label, x + 3 * s, y + 3 * s, s, 1f, 1f, 1f, 1f);
    }

    // ---- clicking -------------------------------------------------------

    /**
     * Handles a click in panel coordinates. Returns the recipe id to auto-fill
     * when an already-selected recipe is clicked again, {@code -2} when the click
     * was consumed (search/filter/select), or {@code -1} when it fell outside.
     */
    public int click(double mouseX, double mouseY, int ox, int oy, int heightPx, int s,
                     Player player, int gridSize) {
        recompute(player, gridSize);
        int w = guiWidth() * s;
        if (mouseX < ox || mouseX >= ox + w || mouseY < oy || mouseY >= oy + heightPx) {
            return -1;
        }
        int fieldX = ox + PAD * s;
        int filterY = oy + PAD * s + SEARCH_H * s + GAP * s;
        int fieldW = w - 2 * PAD * s;
        int filterW = (fieldW - GAP * s) / 2;
        if (inRect(mouseX, mouseY, fieldX, filterY, filterW, FILTER_H * s)) {
            filter = Filter.ALL;
            dirty = true;
            return -2;
        }
        if (inRect(mouseX, mouseY, fieldX + filterW + GAP * s, filterY, filterW, FILTER_H * s)) {
            filter = Filter.CRAFTABLE;
            dirty = true;
            return -2;
        }
        int gridTop = filterY + FILTER_H * s + GAP * s;
        int rows = gridRows(oy, heightPx, gridTop, s);
        int cell = cellAt(mouseX, mouseY, ox, gridTop, rows, s);
        if (cell >= 0) {
            int idx = scrollRow * COLS + cell;
            if (idx < visible.size()) {
                int id = visible.get(idx).id;
                if (id == selected) {
                    return id; // second click activates auto-fill
                }
                selected = id;
            }
        }
        return -2;
    }

    /** Visible grid cell index under the mouse, or -1. */
    private int cellAt(double mouseX, double mouseY, int ox, int gridTop, int rows, int s) {
        int inner = SLOT * s - 2 * s;
        for (int i = 0; i < rows * COLS; i++) {
            int cx = ox + PAD * s + (i % COLS) * SLOT * s;
            int cy = gridTop + (i / COLS) * SLOT * s;
            if (inRect(mouseX, mouseY, cx, cy, inner, inner)) {
                return i;
            }
        }
        return -1;
    }

    private int gridRows(int oy, int heightPx, int gridTop, int s) {
        int avail = (oy + heightPx - PAD * s) - gridTop;
        return Math.max(0, avail / (SLOT * s));
    }

    private static boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
