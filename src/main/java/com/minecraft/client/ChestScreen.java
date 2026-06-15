package com.minecraft.client;

import com.minecraft.block.ChestEntity;
import com.minecraft.item.Inventory;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.render.FontTexture;
import com.minecraft.render.HudRenderer;

import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;

/**
 * The chest screen: 27 chest slots in three rows above the player's inventory.
 * Contents live in a {@link ChestEntity} so they persist while the screen is
 * closed. Modeled on {@link FurnaceScreen}'s slot/cursor mechanics.
 */
public class ChestScreen {

    private static final int SLOT = 20;
    private static final int PAD = 8;
    private static final int TITLE_H = 12;
    private static final int GAP = 6;

    /** Chest slots occupy the indices after the 36 inventory slots. */
    private static final int CHEST_BASE = Inventory.SIZE;

    private boolean visible;
    private ChestEntity chest;
    private ItemStack cursor = ItemStack.empty();

    public boolean isVisible() {
        return visible;
    }

    public void open(ChestEntity chest) {
        this.chest = chest;
        visible = true;
    }

    public void close(Inventory inventory) {
        visible = false;
        chest = null;
        if (!cursor.isEmpty()) {
            int leftover = inventory.add(cursor);
            if (leftover > 0) {
                System.out.println("Inventory full: lost " + leftover + "x "
                        + ItemRegistry.name(cursor.id()));
            }
            cursor = ItemStack.empty();
        }
    }

    public void mouseClick(int button, double mouseX, double mouseY,
                           int width, int height, Inventory inventory) {
        int slot = slotAt(mouseX, mouseY, width, height);
        if (slot < 0) {
            return;
        }
        ItemStack inSlot = getSlot(slot, inventory);
        if (button == GLFW_MOUSE_BUTTON_LEFT) {
            if (cursor.isEmpty()) {
                setSlot(slot, inventory, ItemStack.empty());
                cursor = inSlot;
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
                    if (inSlot.isEmpty()) {
                        setSlot(slot, inventory, ItemStack.empty());
                    }
                }
            } else if (inSlot.isEmpty()) {
                setSlot(slot, inventory, cursor.split(1));
            } else if (cursor.canStackWith(inSlot) && inSlot.count() < inSlot.maxStack()) {
                inSlot.grow(1);
                cursor.shrink(1);
            }
        }
    }

    private ItemStack getSlot(int slot, Inventory inventory) {
        if (slot >= CHEST_BASE) {
            return chest.get(slot - CHEST_BASE);
        }
        return inventory.get(slot);
    }

    private void setSlot(int slot, Inventory inventory, ItemStack stack) {
        ItemStack value = stack == null ? ItemStack.empty() : stack;
        if (slot >= CHEST_BASE) {
            chest.set(slot - CHEST_BASE, value);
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
        hud.text("Chest", px + PAD * s, py + (PAD - 2) * s, s, 0.25f, 0.25f, 0.25f, 1f);

        int hovered = slotAt(mouseX, mouseY, width, height);
        int inner = SLOT * s - s;
        int total = CHEST_BASE + ChestEntity.SIZE;
        for (int slot = 0; slot < total; slot++) {
            int sx = slotX(slot, px, s);
            int sy = slotY(slot, py, s);
            hud.colorQuad(sx, sy, inner, inner, 0.35f, 0.35f, 0.35f, 1f);
            hud.itemStack(getSlot(slot, inventory), sx, sy, inner, s);
            if (slot == hovered) {
                hud.colorQuad(sx, sy, inner, inner, 1f, 1f, 1f, 0.35f);
            }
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

    public int slotAt(double mouseX, double mouseY, int width, int height) {
        int s = HudRenderer.guiScale(width, height);
        int px = panelX(width, s);
        int py = panelY(height, s);
        int inner = SLOT * s - s;
        int total = CHEST_BASE + ChestEntity.SIZE;
        for (int slot = 0; slot < total; slot++) {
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
        // title + 3 chest rows + gap + 3 inv rows + gap + 1 hotbar row + pad.
        return (TITLE_H + 3 * SLOT + GAP + 3 * SLOT + GAP + SLOT + 2 * PAD) * s;
    }

    private static int panelX(int width, int s) {
        return (width - panelWidth(s)) / 2;
    }

    private static int panelY(int height, int s) {
        return (height - panelHeight(s)) / 2;
    }

    /** Column x for any slot (chest and inventory share the 9-wide grid). */
    private static int slotX(int slot, int px, int s) {
        int col = slot >= CHEST_BASE
                ? (slot - CHEST_BASE) % Inventory.HOTBAR_SIZE
                : slot % Inventory.HOTBAR_SIZE;
        return px + (PAD + col * SLOT) * s;
    }

    private static int slotY(int slot, int py, int s) {
        int top = PAD + TITLE_H;
        if (slot >= CHEST_BASE) {
            int row = (slot - CHEST_BASE) / Inventory.HOTBAR_SIZE;
            return py + (top + row * SLOT) * s;
        }
        int invTop = top + 3 * SLOT + GAP;
        if (slot < Inventory.HOTBAR_SIZE) {
            return py + (invTop + 3 * SLOT + GAP) * s;
        }
        return py + (invTop + (slot / Inventory.HOTBAR_SIZE - 1) * SLOT) * s;
    }
}
