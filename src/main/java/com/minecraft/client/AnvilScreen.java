package com.minecraft.client;

import com.minecraft.entity.Player;
import com.minecraft.item.Anvil;
import com.minecraft.item.Enchantments;
import com.minecraft.item.Inventory;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.render.FontTexture;
import com.minecraft.render.HudRenderer;

import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;

/**
 * The anvil screen: a left item slot, a middle sacrifice/enchanted-book slot and
 * a right output slot, with a rename field above. The output is recomputed each
 * frame from {@link Anvil#combine}; taking it spends the XP levels and consumes
 * both inputs.
 */
public class AnvilScreen {

    private static final int SLOT = 20;
    private static final int PAD = 8;
    private static final int TITLE_H = 12;
    private static final int FIELD_H = 12;
    private static final int GAP = 6;

    private static final int LEFT_SLOT = Inventory.SIZE;
    private static final int RIGHT_SLOT = Inventory.SIZE + 1;
    private static final int OUTPUT_SLOT = Inventory.SIZE + 2;
    private static final int MAX_NAME = 30;

    private boolean visible;
    private ItemStack left = ItemStack.empty();
    private ItemStack right = ItemStack.empty();
    private ItemStack cursor = ItemStack.empty();
    private final StringBuilder rename = new StringBuilder();

    public boolean isVisible() {
        return visible;
    }

    public void open() {
        visible = true;
        rename.setLength(0);
    }

    public void close(Inventory inventory) {
        visible = false;
        returnToInventory(inventory, left);
        left = ItemStack.empty();
        returnToInventory(inventory, right);
        right = ItemStack.empty();
        returnToInventory(inventory, cursor);
        cursor = ItemStack.empty();
        rename.setLength(0);
    }

    private void returnToInventory(Inventory inventory, ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            inventory.add(stack);
        }
    }

    /** The live output for the current inputs, or null when there is none. */
    private Anvil.Result result() {
        return Anvil.combine(left, right, rename.toString());
    }

    /** Appends typed characters to the rename field and applies backspaces. */
    public void typed(String typed, int backspaces) {
        for (int i = 0; i < backspaces && rename.length() > 0; i++) {
            rename.setLength(rename.length() - 1);
        }
        if (typed != null) {
            for (int i = 0; i < typed.length() && rename.length() < MAX_NAME; i++) {
                char c = typed.charAt(i);
                if (c >= ' ' && c < 127) {
                    rename.append(c);
                }
            }
        }
    }

    public void mouseClick(int button, double mouseX, double mouseY,
                           int width, int height, Player player) {
        int slot = slotAt(mouseX, mouseY, width, height);
        if (slot < 0) {
            return;
        }
        if (slot == OUTPUT_SLOT) {
            takeOutput(player);
            return;
        }
        ItemStack inSlot = getSlot(slot, player.inventory);
        if (button == GLFW_MOUSE_BUTTON_LEFT) {
            if (cursor.isEmpty()) {
                setSlot(slot, player.inventory, ItemStack.empty());
                cursor = inSlot;
            } else if (inSlot.isEmpty()) {
                setSlot(slot, player.inventory, cursor);
                cursor = ItemStack.empty();
            } else if (cursor.canStackWith(inSlot)) {
                int leftover = inSlot.grow(cursor.count());
                cursor.shrink(cursor.count() - leftover);
            } else {
                setSlot(slot, player.inventory, cursor);
                cursor = inSlot;
            }
        } else if (button == GLFW_MOUSE_BUTTON_RIGHT) {
            if (cursor.isEmpty()) {
                if (!inSlot.isEmpty()) {
                    cursor = inSlot.split((inSlot.count() + 1) / 2);
                    normalize(slot, player.inventory);
                }
            } else if (inSlot.isEmpty()) {
                setSlot(slot, player.inventory, cursor.split(1));
            } else if (cursor.canStackWith(inSlot) && inSlot.count() < inSlot.maxStack()) {
                inSlot.grow(1);
                cursor.shrink(1);
            }
        }
    }

    /** Takes the combined result onto the cursor, paying its XP cost. */
    private void takeOutput(Player player) {
        Anvil.Result out = result();
        if (out == null) {
            return;
        }
        if (player.xpLevel < out.xpCost()) {
            return;
        }
        if (!cursor.isEmpty()) {
            return; // need a free hand to take the result
        }
        if (!player.spendLevels(out.xpCost())) {
            return;
        }
        cursor = out.output();
        left = ItemStack.empty();
        right = ItemStack.empty();
        rename.setLength(0);
        com.minecraft.audio.Sound.playAt("random.anvil_use", player.x, player.y, player.z, 0.6f, 1f);
    }

    private void normalize(int slot, Inventory inventory) {
        if (getSlot(slot, inventory).isEmpty()) {
            setSlot(slot, inventory, ItemStack.empty());
        }
    }

    private ItemStack getSlot(int slot, Inventory inventory) {
        if (slot == LEFT_SLOT) {
            return left;
        }
        if (slot == RIGHT_SLOT) {
            return right;
        }
        return inventory.get(slot);
    }

    private void setSlot(int slot, Inventory inventory, ItemStack stack) {
        ItemStack value = stack == null ? ItemStack.empty() : stack;
        if (slot == LEFT_SLOT) {
            left = value;
        } else if (slot == RIGHT_SLOT) {
            right = value;
        } else {
            inventory.set(slot, value);
        }
    }

    public void render(HudRenderer hud, int width, int height,
                       Player player, double mouseX, double mouseY) {
        int s = HudRenderer.guiScale(width, height);
        int px = panelX(width, s);
        int py = panelY(height, s);
        hud.colorQuad(0, 0, width, height, 0, 0, 0, 0.55f);
        hud.colorQuad(px, py, panelWidth(s), panelHeight(s), 0.78f, 0.78f, 0.78f, 1f);
        hud.text("Repair & Name", px + PAD * s, py + (PAD - 2) * s, s, 0.25f, 0.25f, 0.25f, 1f);

        // Rename field.
        int fx = px + PAD * s;
        int fy = py + (PAD + TITLE_H) * s;
        int fw = panelWidth(s) - 2 * PAD * s;
        hud.colorQuad(fx, fy, fw, FIELD_H * s, 0.2f, 0.2f, 0.2f, 1f);
        String shown = rename.length() == 0 ? "(rename)" : rename.toString();
        hud.text(shown + "_", fx + 2 * s, fy + 3 * s, s,
                rename.length() == 0 ? 0.5f : 1f, rename.length() == 0 ? 0.5f : 1f,
                rename.length() == 0 ? 0.5f : 1f, 1f);

        int inner = SLOT * s - s;
        int hovered = slotAt(mouseX, mouseY, width, height);
        Anvil.Result out = result();
        for (int slot = LEFT_SLOT; slot <= OUTPUT_SLOT; slot++) {
            int sx = slotX(slot, px, s);
            int sy = slotY(slot, py, s);
            hud.colorQuad(sx, sy, inner, inner,
                    slot == OUTPUT_SLOT ? 0.45f : 0.35f, 0.35f, 0.35f, 1f);
            ItemStack content = slot == OUTPUT_SLOT
                    ? (out == null ? ItemStack.empty() : out.output())
                    : getSlot(slot, player.inventory);
            hud.itemStack(content, sx, sy, inner, s);
            if (slot == hovered) {
                hud.colorQuad(sx, sy, inner, inner, 1f, 1f, 1f, 0.35f);
            }
        }
        // Plus and equals glyphs between the slots.
        hud.text("+", slotX(LEFT_SLOT, px, s) + SLOT * s, slotY(LEFT_SLOT, py, s) + 6 * s, s,
                0.2f, 0.2f, 0.2f, 1f);
        hud.text("=", slotX(RIGHT_SLOT, px, s) + SLOT * s, slotY(RIGHT_SLOT, py, s) + 6 * s, s,
                0.2f, 0.2f, 0.2f, 1f);

        // XP cost under the output.
        if (out != null) {
            boolean afford = player.xpLevel >= out.xpCost();
            String cost = "Cost: " + out.xpCost();
            hud.text(cost, slotX(OUTPUT_SLOT, px, s), slotY(OUTPUT_SLOT, py, s) + SLOT * s, s,
                    afford ? 0.2f : 0.6f, afford ? 0.7f : 0.2f, 0.2f, 1f);
        }

        // Player inventory rows.
        for (int slot = 0; slot < Inventory.SIZE; slot++) {
            int sx = slotX(slot, px, s);
            int sy = slotY(slot, py, s);
            hud.colorQuad(sx, sy, inner, inner, 0.35f, 0.35f, 0.35f, 1f);
            hud.itemStack(player.inventory.get(slot), sx, sy, inner, s);
            if (slot == hovered) {
                hud.colorQuad(sx, sy, inner, inner, 1f, 1f, 1f, 0.35f);
            }
        }

        if (!cursor.isEmpty()) {
            hud.itemStack(cursor, (float) mouseX - inner / 2f, (float) mouseY - inner / 2f, inner, s);
        } else if (hovered >= 0 && hovered != OUTPUT_SLOT) {
            ItemStack under = getSlot(hovered, player.inventory);
            if (!under.isEmpty()) {
                String name = displayName(under);
                float tx = (float) mouseX + 6 * s;
                float ty = (float) mouseY - 8 * s;
                hud.colorQuad(tx - 2 * s, ty - 2 * s,
                        FontTexture.textWidth(name) * s + 4 * s, FontTexture.GLYPH_HEIGHT * s + 3 * s,
                        0.1f, 0.05f, 0.25f, 0.9f);
                hud.text(name, tx, ty, s, 1f, 1f, 1f, 1f);
            }
        }
    }

    private static String displayName(ItemStack stack) {
        String custom = Enchantments.customName(stack);
        return custom != null && !custom.isEmpty() ? custom : ItemRegistry.name(stack.id());
    }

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
        return (TITLE_H + FIELD_H + GAP + 2 * SLOT + GAP + 4 * SLOT + GAP + 2 * PAD) * s;
    }

    private static int panelX(int width, int s) {
        return (width - panelWidth(s)) / 2;
    }

    private static int panelY(int height, int s) {
        return (height - panelHeight(s)) / 2;
    }

    /** Left edge of the three-slot input/output group, centered in the panel. */
    private static int anvilGroupX(int px, int s) {
        int group = 5 * SLOT; // left + gap + right + gap + output
        return px + (Inventory.HOTBAR_SIZE * SLOT + 2 * PAD - group) / 2 * s;
    }

    private static int slotX(int slot, int px, int s) {
        if (slot == LEFT_SLOT) {
            return anvilGroupX(px, s);
        }
        if (slot == RIGHT_SLOT) {
            return anvilGroupX(px, s) + 2 * SLOT * s;
        }
        if (slot == OUTPUT_SLOT) {
            return anvilGroupX(px, s) + 4 * SLOT * s;
        }
        return px + (PAD + slot % Inventory.HOTBAR_SIZE * SLOT) * s;
    }

    private static int slotY(int slot, int py, int s) {
        int top = PAD + TITLE_H + FIELD_H + GAP;
        if (slot == LEFT_SLOT || slot == RIGHT_SLOT || slot == OUTPUT_SLOT) {
            return py + top * s;
        }
        int invTop = top + 2 * SLOT + GAP;
        if (slot < Inventory.HOTBAR_SIZE) {
            return py + (invTop + 3 * SLOT + GAP) * s;
        }
        return py + (invTop + (slot / Inventory.HOTBAR_SIZE - 1) * SLOT) * s;
    }
}
