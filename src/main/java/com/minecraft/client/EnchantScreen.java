package com.minecraft.client;

import com.minecraft.entity.Player;
import com.minecraft.item.Enchantment;
import com.minecraft.item.Enchantments;
import com.minecraft.item.Inventory;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.render.FontTexture;
import com.minecraft.render.HudRenderer;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;

/**
 * The enchanting table screen: an item slot and a lapis slot on the left, three
 * generated enchantment offers on the right. Each offer shows a garbled
 * "galactic" label, its lapis cost and the minimum level it needs; hovering
 * reveals the real enchantment. Clicking an affordable offer applies it.
 */
public class EnchantScreen {

    private static final int SLOT = 20;
    private static final int PAD = 8;
    private static final int TITLE_H = 12;
    private static final int GAP = 6;
    private static final int ITEM_SLOT = Inventory.SIZE;
    private static final int LAPIS_SLOT = Inventory.SIZE + 1;

    /** A single enchantment offer. */
    private record Offer(Enchantment enchant, int level, int xpReq, int lapis, String galactic) {
    }

    private boolean visible;
    private ItemStack item = ItemStack.empty();
    private ItemStack lapis = ItemStack.empty();
    private ItemStack cursor = ItemStack.empty();
    private final Offer[] offers = new Offer[3];
    private int bookshelves;
    private final Random rng = new Random();
    private String lastItemKey = "";

    public boolean isVisible() {
        return visible;
    }

    public void open(int bookshelves) {
        this.bookshelves = Math.min(15, bookshelves);
        visible = true;
        regenerate();
    }

    public void close(Inventory inventory) {
        visible = false;
        returnToInventory(inventory, item);
        item = ItemStack.empty();
        returnToInventory(inventory, lapis);
        lapis = ItemStack.empty();
        returnToInventory(inventory, cursor);
        cursor = ItemStack.empty();
        for (int i = 0; i < 3; i++) {
            offers[i] = null;
        }
    }

    private void returnToInventory(Inventory inventory, ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            inventory.add(stack);
        }
    }

    /** Builds three offers from the inserted item, scaled by bookshelves. */
    private void regenerate() {
        for (int i = 0; i < 3; i++) {
            offers[i] = null;
        }
        if (item.isEmpty() || Enchantments.isEnchanted(item)) {
            return;
        }
        List<Enchantment> pool = new ArrayList<>();
        for (Enchantment e : Enchantment.values()) {
            if (e.canApplyTo(item.id())) {
                pool.add(e);
            }
        }
        if (pool.isEmpty()) {
            return;
        }
        int power = bookshelves * 2; // 0..30
        for (int i = 0; i < 3; i++) {
            int lapisCost = i + 1;
            int xpReq;
            if (i == 0) {
                xpReq = Math.max(1, 1 + power / 4 + rng.nextInt(2));
            } else if (i == 1) {
                xpReq = Math.max(2, power / 2 + rng.nextInt(3));
            } else {
                xpReq = Math.max(3, power * 3 / 4 + 3 + rng.nextInt(3));
            }
            xpReq = Math.min(30, xpReq);
            Enchantment e = pool.get(rng.nextInt(pool.size()));
            int level = Math.max(1, Math.min(e.maxLevel,
                    Math.round((i + 1) / 3f * e.maxLevel)));
            offers[i] = new Offer(e, level, xpReq, lapisCost, galactic(8 + rng.nextInt(8)));
        }
    }

    /** A random run of letters standing in for the galactic alphabet. */
    private String galactic(int len) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) {
            sb.append((char) ('a' + rng.nextInt(26)));
        }
        return sb.toString();
    }

    public void mouseClick(int button, double mouseX, double mouseY,
                           int width, int height, Player player) {
        // Offer buttons first.
        int offer = offerAt(mouseX, mouseY, width, height);
        if (offer >= 0) {
            applyOffer(offer, player);
            return;
        }
        int slot = slotAt(mouseX, mouseY, width, height);
        if (slot < 0) {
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
        } else if (!cursor.isEmpty() && inSlot.isEmpty()) {
            setSlot(slot, player.inventory, cursor.split(1));
        } else if (cursor.isEmpty() && !inSlot.isEmpty()) {
            cursor = inSlot.split((inSlot.count() + 1) / 2);
            if (getSlot(slot, player.inventory).isEmpty()) {
                setSlot(slot, player.inventory, ItemStack.empty());
            }
        }
        if (slot == ITEM_SLOT) {
            regenerate();
        }
    }

    private void applyOffer(int i, Player player) {
        Offer offer = offers[i];
        if (offer == null || item.isEmpty()) {
            return;
        }
        if (player.xpLevel < offer.xpReq() || lapis.count() < offer.lapis()) {
            return;
        }
        if (!player.spendLevels(offer.xpReq())) {
            return;
        }
        lapis.shrink(offer.lapis());
        if (lapis.isEmpty()) {
            lapis = ItemStack.empty();
        }
        Enchantments.apply(item, offer.enchant(), offer.level());
        com.minecraft.audio.Sound.playAt("random.click", player.x, player.y, player.z, 0.7f, 1.4f);
        regenerate();
    }

    private ItemStack getSlot(int slot, Inventory inventory) {
        if (slot == ITEM_SLOT) {
            return item;
        }
        if (slot == LAPIS_SLOT) {
            return lapis;
        }
        return inventory.get(slot);
    }

    private void setSlot(int slot, Inventory inventory, ItemStack stack) {
        ItemStack value = stack == null ? ItemStack.empty() : stack;
        if (slot == ITEM_SLOT) {
            item = value;
        } else if (slot == LAPIS_SLOT) {
            lapis = value;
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
        hud.text("Enchant", px + PAD * s, py + (PAD - 2) * s, s, 0.25f, 0.25f, 0.25f, 1f);

        int inner = SLOT * s - s;
        int hovered = slotAt(mouseX, mouseY, width, height);
        for (int slot = ITEM_SLOT; slot <= LAPIS_SLOT; slot++) {
            int sx = slotX(slot, px, s);
            int sy = slotY(slot, py, s);
            hud.colorQuad(sx, sy, inner, inner, 0.35f, 0.35f, 0.4f, 1f);
            hud.itemStack(getSlot(slot, player.inventory), sx, sy, inner, s);
            if (slot == hovered) {
                hud.colorQuad(sx, sy, inner, inner, 1f, 1f, 1f, 0.35f);
            }
        }
        hud.text("Lapis: " + lapis.count(), slotX(LAPIS_SLOT, px, s) + SLOT * s,
                slotY(LAPIS_SLOT, py, s) + 4 * s, s, 0.2f, 0.2f, 0.45f, 1f);

        // Player inventory rows.
        for (int slot = 0; slot < Inventory.SIZE; slot++) {
            int sx = slotX(slot, px, s);
            int sy = slotY(slot, py, s);
            hud.colorQuad(sx, sy, inner, inner, 0.35f, 0.35f, 0.4f, 1f);
            hud.itemStack(player.inventory.get(slot), sx, sy, inner, s);
            if (slot == hovered) {
                hud.colorQuad(sx, sy, inner, inner, 1f, 1f, 1f, 0.35f);
            }
        }

        // Offer rows.
        int hoverOffer = offerAt(mouseX, mouseY, width, height);
        for (int i = 0; i < 3; i++) {
            int ox = offerX(px, s);
            int oy = offerY(i, py, s);
            int ow = offerWidth(s);
            int oh = 14 * s;
            Offer offer = offers[i];
            boolean affordable = offer != null
                    && player.xpLevel >= offer.xpReq() && lapis.count() >= offer.lapis();
            float shade = offer == null ? 0.3f : (affordable ? 0.5f : 0.4f);
            hud.colorQuad(ox, oy, ow, oh, shade, shade, shade + 0.05f, 1f);
            if (offer == null) {
                continue;
            }
            if (i == hoverOffer && affordable) {
                hud.colorQuad(ox, oy, ow, oh, 1f, 1f, 1f, 0.25f);
            }
            hud.text(Integer.toString(offer.lapis()), ox + 2 * s, oy + 4 * s, s,
                    0.2f, 0.2f, 0.8f, 1f);
            String galactic = i == hoverOffer
                    ? offer.enchant().label(offer.level()) : offer.galactic();
            hud.text(galactic, ox + 12 * s, oy + 4 * s, s, 0.15f, 0.15f, 0.15f, 1f);
            String lvl = Integer.toString(offer.xpReq());
            hud.text(lvl, ox + ow - FontTexture.textWidth(lvl) * s - 3 * s, oy + 4 * s, s,
                    affordable ? 0.2f : 0.6f, affordable ? 0.7f : 0.2f, 0.2f, 1f);
        }

        if (!cursor.isEmpty()) {
            hud.itemStack(cursor, (float) mouseX - inner / 2f, (float) mouseY - inner / 2f, inner, s);
        }
    }

    private int offerAt(double mouseX, double mouseY, int width, int height) {
        int s = HudRenderer.guiScale(width, height);
        int px = panelX(width, s);
        int py = panelY(height, s);
        int ox = offerX(px, s);
        int ow = offerWidth(s);
        int oh = 14 * s;
        for (int i = 0; i < 3; i++) {
            int oy = offerY(i, py, s);
            if (offers[i] != null && mouseX >= ox && mouseX < ox + ow
                    && mouseY >= oy && mouseY < oy + oh) {
                return i;
            }
        }
        return -1;
    }

    public int slotAt(double mouseX, double mouseY, int width, int height) {
        int s = HudRenderer.guiScale(width, height);
        int px = panelX(width, s);
        int py = panelY(height, s);
        int inner = SLOT * s - s;
        for (int slot = 0; slot < Inventory.SIZE; slot++) {
            int sx = slotX(slot, px, s);
            int sy = slotY(slot, py, s);
            if (mouseX >= sx && mouseX < sx + inner && mouseY >= sy && mouseY < sy + inner) {
                return slot;
            }
        }
        for (int slot = ITEM_SLOT; slot <= LAPIS_SLOT; slot++) {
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

    private static int offerX(int px, int s) {
        return px + (PAD + 3 * SLOT) * s;
    }

    private static int offerWidth(int s) {
        return (5 * SLOT) * s;
    }

    private static int offerY(int i, int py, int s) {
        return py + (PAD + TITLE_H + i * 16) * s;
    }

    private static int slotX(int slot, int px, int s) {
        if (slot == ITEM_SLOT) {
            return px + PAD * s;
        }
        if (slot == LAPIS_SLOT) {
            return px + (PAD + SLOT) * s;
        }
        return px + (PAD + slot % Inventory.HOTBAR_SIZE * SLOT) * s;
    }

    private static int slotY(int slot, int py, int s) {
        int top = PAD + TITLE_H;
        if (slot == ITEM_SLOT || slot == LAPIS_SLOT) {
            return py + (top + SLOT) * s;
        }
        int invTop = top + 3 * SLOT + GAP;
        if (slot < Inventory.HOTBAR_SIZE) {
            return py + (invTop + 3 * SLOT + GAP) * s;
        }
        return py + (invTop + (slot / Inventory.HOTBAR_SIZE - 1) * SLOT) * s;
    }
}
