package com.minecraft.client;

import com.minecraft.block.FurnaceEntity;
import com.minecraft.item.Inventory;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.item.Smelting;
import com.minecraft.render.FontTexture;
import com.minecraft.render.HudRenderer;

import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;

/**
 * The furnace screen: input above the flame, fuel below it, output to the
 * right, player inventory underneath. Slot contents live in the
 * {@link FurnaceEntity}, so smelting carries on while the screen is closed.
 */
public class FurnaceScreen {

    private static final int SLOT = 20;       // GUI pixels per slot cell
    private static final int PAD = 8;         // panel padding
    private static final int TITLE_H = 12;    // title strip height
    private static final int GAP = 6;         // gap between sections
    private static final int ARROW_W = 16;    // smelt arrow width

    private static final int INPUT_SLOT = Inventory.SIZE;
    private static final int FUEL_SLOT = Inventory.SIZE + 1;
    private static final int OUTPUT_SLOT = Inventory.SIZE + 2;

    private boolean visible;
    private FurnaceEntity furnace;
    private ItemStack cursor = ItemStack.empty();

    public boolean isVisible() {
        return visible;
    }

    public void open(FurnaceEntity furnace) {
        this.furnace = furnace;
        visible = true;
    }

    /** Closes the screen; only the cursor stack returns to the inventory. */
    public void close(Inventory inventory) {
        visible = false;
        furnace = null;
        if (!cursor.isEmpty()) {
            int leftover = inventory.add(cursor);
            if (leftover > 0) {
                System.out.println("Inventory full: lost " + leftover + "x "
                        + ItemRegistry.name(cursor.id()));
            }
            cursor = ItemStack.empty();
        }
    }

    /** Handles a mouse press in window coordinates. */
    public void mouseClick(int button, double mouseX, double mouseY,
                           int width, int height, Inventory inventory) {
        int slot = slotAt(mouseX, mouseY, width, height);
        if (slot < 0) {
            return;
        }
        if (slot == OUTPUT_SLOT) {
            takeOutput(button);
            return;
        }
        ItemStack inSlot = getSlot(slot, inventory);
        if (button == GLFW_MOUSE_BUTTON_LEFT) {
            if (cursor.isEmpty()) {
                cursor = inSlot;
                setSlot(slot, inventory, ItemStack.empty());
            } else if (inSlot.isEmpty()) {
                setSlot(slot, inventory, cursor);
                cursor = ItemStack.empty();
            } else if (cursor.canStackWith(inSlot)) {
                int leftover = inSlot.grow(cursor.count());
                cursor.shrink(cursor.count() - leftover);
            } else {
                setSlot(slot, inventory, cursor);
                cursor = inSlot;
            }
        } else if (button == GLFW_MOUSE_BUTTON_RIGHT) {
            if (cursor.isEmpty()) {
                if (!inSlot.isEmpty()) {
                    cursor = inSlot.split((inSlot.count() + 1) / 2);
                    normalize(slot, inventory);
                }
            } else if (inSlot.isEmpty()) {
                setSlot(slot, inventory, cursor.split(1));
            } else if (cursor.canStackWith(inSlot) && inSlot.count() < inSlot.maxStack()) {
                inSlot.grow(1);
                cursor.shrink(1);
            }
        }
    }

    /** The output slot only gives: pick up or merge onto the cursor. */
    private void takeOutput(int button) {
        ItemStack out = furnace.output;
        if (out.isEmpty()) {
            return;
        }
        if (cursor.isEmpty()) {
            if (button == GLFW_MOUSE_BUTTON_RIGHT) {
                cursor = out.split((out.count() + 1) / 2);
            } else {
                cursor = out;
                furnace.output = ItemStack.empty();
            }
        } else if (cursor.canStackWith(out)
                && cursor.count() + out.count() <= cursor.maxStack()) {
            cursor.grow(out.count());
            furnace.output = ItemStack.empty();
        }
        if (furnace.output.isEmpty()) {
            furnace.output = ItemStack.empty();
        }
    }

    /** Replaces a drained stack with the canonical empty stack. */
    private void normalize(int slot, Inventory inventory) {
        if (getSlot(slot, inventory).isEmpty()) {
            setSlot(slot, inventory, ItemStack.empty());
        }
    }

    private ItemStack getSlot(int slot, Inventory inventory) {
        if (slot == INPUT_SLOT) {
            return furnace.input;
        }
        if (slot == FUEL_SLOT) {
            return furnace.fuel;
        }
        if (slot == OUTPUT_SLOT) {
            return furnace.output;
        }
        return inventory.get(slot);
    }

    private void setSlot(int slot, Inventory inventory, ItemStack stack) {
        ItemStack value = stack == null ? ItemStack.empty() : stack;
        if (slot == INPUT_SLOT) {
            furnace.input = value;
        } else if (slot == FUEL_SLOT) {
            furnace.fuel = value;
        } else if (slot == OUTPUT_SLOT) {
            furnace.output = value;
        } else {
            inventory.set(slot, value);
        }
    }

    public void render(HudRenderer hud, int width, int height,
                       Inventory inventory, double mouseX, double mouseY) {
        int s = HudRenderer.guiScale(width, height);
        int px = panelX(width, s);
        int py = panelY(height, s);

        hud.colorQuad(0, 0, width, height, 0, 0, 0, 0.55f);
        hud.colorQuad(px, py, panelWidth(s), panelHeight(s), 0.78f, 0.78f, 0.78f, 1f);
        hud.text("Furnace", px + PAD * s, py + (PAD - 2) * s, s, 0.25f, 0.25f, 0.25f, 1f);

        int hovered = slotAt(mouseX, mouseY, width, height);
        int inner = SLOT * s - s;
        for (int slot = 0; slot <= OUTPUT_SLOT; slot++) {
            int sx = slotX(slot, px, s);
            int sy = slotY(slot, py, s);
            hud.colorQuad(sx, sy, inner, inner,
                    slot == OUTPUT_SLOT ? 0.45f : 0.35f,
                    slot == OUTPUT_SLOT ? 0.42f : 0.35f,
                    0.35f, 1f);
            hud.itemStack(getSlot(slot, inventory), sx, sy, inner, s);
            if (slot == hovered) {
                hud.colorQuad(sx, sy, inner, inner, 1f, 1f, 1f, 0.35f);
            }
        }

        // Flame between input and fuel, draining downward as the fuel burns.
        int fx = slotX(INPUT_SLOT, px, s);
        int fy = py + (PAD + TITLE_H + SLOT) * s;
        hud.colorQuad(fx + 4 * s, fy + 2 * s, inner - 8 * s, inner - 4 * s,
                0.55f, 0.55f, 0.55f, 1f);
        if (furnace.burning() && furnace.fuelTotal > 0) {
            float frac = furnace.burnTime / (float) furnace.fuelTotal;
            int barH = Math.max(s, Math.round((inner - 4 * s) * frac));
            hud.colorQuad(fx + 4 * s, fy + 2 * s + (inner - 4 * s) - barH,
                    inner - 8 * s, barH, 1f, 0.55f, 0.1f, 1f);
        }

        // Smelt arrow with cook progress filling it.
        int ax = fx + SLOT * s;
        int ay = fy + (SLOT / 2 - 2) * s;
        hud.text("->", ax + 2 * s, fy + (SLOT / 2 - 4) * s, s, 0.3f, 0.3f, 0.3f, 1f);
        hud.colorQuad(ax + s, ay + 6 * s, (ARROW_W - 4) * s, 2 * s, 0.55f, 0.55f, 0.55f, 1f);
        if (furnace.cookTime > 0) {
            float frac = furnace.cookTime / (float) Smelting.SMELT_TICKS;
            hud.colorQuad(ax + s, ay + 6 * s, Math.round((ARROW_W - 4) * s * frac), 2 * s,
                    1f, 1f, 1f, 1f);
        }

        if (!cursor.isEmpty()) {
            hud.itemStack(cursor, (float) mouseX - inner / 2f, (float) mouseY - inner / 2f, inner, s);
        } else if (hovered >= 0) {
            ItemStack under = getSlot(hovered, inventory);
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

    /** Slot index under the mouse, or -1. */
    public int slotAt(double mouseX, double mouseY, int width, int height) {
        int s = HudRenderer.guiScale(width, height);
        int px = panelX(width, s);
        int py = panelY(height, s);
        int inner = SLOT * s - s;
        for (int slot = 0; slot <= OUTPUT_SLOT; slot++) {
            int sx = slotX(slot, px, s);
            int sy = slotY(slot, py, s);
            if (mouseX >= sx && mouseX < sx + inner && mouseY >= sy && mouseY < sy + inner) {
                return slot;
            }
        }
        return -1;
    }

    private static int panelWidth(int s) {
        return (Inventory.HOTBAR_SIZE * SLOT + 2 * PAD) * s;
    }

    private static int panelHeight(int s) {
        return (TITLE_H + 3 * SLOT + GAP + 4 * SLOT + GAP + 2 * PAD) * s;
    }

    private static int panelX(int width, int s) {
        return (width - panelWidth(s)) / 2;
    }

    private static int panelY(int height, int s) {
        return (height - panelHeight(s)) / 2;
    }

    /** Left edge of the input/flame/fuel column, centering the whole group. */
    private static int furnaceGroupX(int px, int s) {
        int group = SLOT + ARROW_W + SLOT;
        return px + (Inventory.HOTBAR_SIZE * SLOT + 2 * PAD - group) / 2 * s;
    }

    private static int slotX(int slot, int px, int s) {
        if (slot == INPUT_SLOT || slot == FUEL_SLOT) {
            return furnaceGroupX(px, s);
        }
        if (slot == OUTPUT_SLOT) {
            return furnaceGroupX(px, s) + (SLOT + ARROW_W) * s;
        }
        return px + (PAD + slot % Inventory.HOTBAR_SIZE * SLOT) * s;
    }

    private static int slotY(int slot, int py, int s) {
        int top = PAD + TITLE_H;
        if (slot == INPUT_SLOT) {
            return py + top * s;
        }
        if (slot == FUEL_SLOT) {
            return py + (top + 2 * SLOT) * s;
        }
        if (slot == OUTPUT_SLOT) {
            return py + (top + SLOT) * s;
        }
        int invTop = top + 3 * SLOT + GAP;
        if (slot < Inventory.HOTBAR_SIZE) {
            return py + (invTop + 3 * SLOT + GAP) * s;
        }
        return py + (invTop + (slot / Inventory.HOTBAR_SIZE - 1) * SLOT) * s;
    }
}
