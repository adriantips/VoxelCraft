package com.minecraft.client;

import com.minecraft.entity.Player;
import com.minecraft.entity.StatusEffect;
import com.minecraft.entity.mob.Villager;
import com.minecraft.item.ItemRegistry;
import com.minecraft.item.ItemStack;
import com.minecraft.render.HudRenderer;
import com.minecraft.village.TradeOffer;

import java.util.List;

import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;

/**
 * The villager trade screen: a scrollable list of offers, each showing the
 * input(s), the output and a remaining-uses bar. Clicking an affordable, in-
 * stock offer performs the trade — inputs leave the inventory, the output is
 * added, and the villager's reputation ticks up. Emerald costs are discounted
 * by reputation and the Hero of the Village effect.
 */
public class TradeScreen {

    private static final int SLOT = 20;
    private static final int PAD = 8;
    private static final int TITLE_H = 14;
    private static final int ROW_H = 22;
    private static final int MAX_VISIBLE = 6;

    private boolean visible;
    private Villager villager;
    private int scroll;
    private String status = "";

    public boolean isVisible() {
        return visible;
    }

    public void open(Villager villager) {
        this.villager = villager;
        this.scroll = 0;
        this.status = "";
        visible = true;
    }

    public void close() {
        visible = false;
        villager = null;
    }

    public Villager villager() {
        return villager;
    }

    /** Scrolls the visible window of trades (mouse wheel). */
    public void scroll(int amount) {
        int max = Math.max(0, villager.unlockedCount() - MAX_VISIBLE);
        scroll = Math.max(0, Math.min(max, scroll - amount));
    }

    /** Combined trade discount: reputation tier plus Hero of the Village. */
    private double discount(Player player) {
        return com.minecraft.village.Trades.discount(villager.reputation(),
                player.hasEffect(StatusEffect.HERO_OF_VILLAGE));
    }

    public void mouseClick(int button, double mouseX, double mouseY,
                           int width, int height, Player player) {
        if (button != GLFW_MOUSE_BUTTON_LEFT) {
            return;
        }
        int row = rowAt(mouseX, mouseY, width, height);
        if (row < 0) {
            return;
        }
        attemptTrade(player, villager.trades().get(row));
    }

    private void attemptTrade(Player player, TradeOffer offer) {
        if (!offer.available()) {
            status = "Out of stock";
            return;
        }
        double discount = discount(player);
        int need1 = offer.effectiveInputCount(discount);
        int need2 = offer.effectiveInput2Count(discount);
        if (player.inventory.count(offer.inputId) < need1
                || (offer.input2Id != 0 && player.inventory.count(offer.input2Id) < need2)) {
            status = "Not enough " + ItemRegistry.name(offer.inputId);
            return;
        }
        // Room check: a non-stacking item needs a free slot; emeralds/blocks merge.
        ItemStack out = new ItemStack(offer.outputId, offer.outputCount);
        // Deduct inputs, then add the output (anything that does not fit is lost,
        // matching the rest of the game's no-dropped-items behaviour).
        player.inventory.remove(offer.inputId, need1);
        if (offer.input2Id != 0) {
            player.inventory.remove(offer.input2Id, need2);
        }
        int leftover = player.inventory.add(out);
        villager.onTraded(offer);
        status = leftover > 0 ? "Traded (inventory full!)" : "Traded!";
    }

    public void render(HudRenderer hud, int width, int height, Player player,
                       double mouseX, double mouseY) {
        int s = HudRenderer.guiScale(width, height);
        int px = panelX(width, s);
        int py = panelY(height, s);

        hud.colorQuad(0, 0, width, height, 0, 0, 0, 0.55f);
        hud.colorQuad(px, py, panelWidth(s), panelHeight(s), 0.78f, 0.78f, 0.78f, 1f);
        String title = villager.profession().name().charAt(0)
                + villager.profession().name().substring(1).toLowerCase();
        hud.text(title + " - rep " + villager.reputation(),
                px + PAD * s, py + (PAD - 2) * s, s, 0.2f, 0.2f, 0.2f, 1f);

        List<TradeOffer> trades = villager.trades();
        int unlocked = villager.unlockedCount();
        double discount = discount(player);
        int hovered = rowAt(mouseX, mouseY, width, height);
        int inner = (SLOT - 2) * s;

        for (int i = 0; i < MAX_VISIBLE; i++) {
            int index = scroll + i;
            if (index >= unlocked) {
                break;
            }
            TradeOffer offer = trades.get(index);
            int rowY = py + (PAD + TITLE_H + i * ROW_H) * s;
            boolean affordable = canAfford(player, offer, discount) && offer.available();
            hud.colorQuad(px + PAD * s, rowY, panelWidth(s) - 2 * PAD * s, (ROW_H - 2) * s,
                    affordable ? 0.42f : 0.3f, affordable ? 0.42f : 0.3f, 0.3f, 1f);
            if (index == hovered && affordable) {
                hud.colorQuad(px + PAD * s, rowY, panelWidth(s) - 2 * PAD * s, (ROW_H - 2) * s,
                        1f, 1f, 1f, 0.25f);
            }

            int cellX = px + (PAD + 2) * s;
            int need1 = offer.effectiveInputCount(discount);
            hud.itemStack(new ItemStack(offer.inputId, need1), cellX, rowY + s, inner, s);
            int cursorX = cellX + SLOT * s;
            if (offer.input2Id != 0) {
                hud.text("+", cursorX - 6 * s, rowY + 6 * s, s, 0.2f, 0.2f, 0.2f, 1f);
                hud.itemStack(new ItemStack(offer.input2Id, offer.effectiveInput2Count(discount)),
                        cursorX, rowY + s, inner, s);
                cursorX += SLOT * s;
            }
            hud.text("->", cursorX, rowY + 6 * s, s, 0.2f, 0.2f, 0.2f, 1f);
            cursorX += 14 * s;
            hud.itemStack(new ItemStack(offer.outputId, offer.outputCount), cursorX, rowY + s, inner, s);

            // Uses bar on the right edge.
            int barX = px + panelWidth(s) - PAD * s - 24 * s;
            float frac = 1f - offer.uses / (float) offer.maxUses;
            hud.colorQuad(barX, rowY + 8 * s, 22 * s, 3 * s, 0.15f, 0.15f, 0.15f, 1f);
            hud.colorQuad(barX, rowY + 8 * s, Math.round(22 * s * Math.max(0f, frac)), 3 * s,
                    0.3f, 0.8f, 0.3f, 1f);
            if (!offer.available()) {
                hud.colorQuad(px + PAD * s, rowY, panelWidth(s) - 2 * PAD * s, (ROW_H - 2) * s,
                        0.1f, 0.1f, 0.1f, 0.5f);
            }
        }

        if (!status.isEmpty()) {
            hud.text(status, px + PAD * s, py + panelHeight(s) - (PAD + 8) * s, s,
                    0.9f, 0.9f, 0.6f, 1f);
        }
    }

    private boolean canAfford(Player player, TradeOffer offer, double discount) {
        if (player.inventory.count(offer.inputId) < offer.effectiveInputCount(discount)) {
            return false;
        }
        return offer.input2Id == 0
                || player.inventory.count(offer.input2Id) >= offer.effectiveInput2Count(discount);
    }

    /** Trade row index under the mouse, or -1. */
    public int rowAt(double mouseX, double mouseY, int width, int height) {
        if (villager == null) {
            return -1;
        }
        int s = HudRenderer.guiScale(width, height);
        int px = panelX(width, s);
        int py = panelY(height, s);
        if (mouseX < px + PAD * s || mouseX > px + panelWidth(s) - PAD * s) {
            return -1;
        }
        int unlocked = villager.unlockedCount();
        for (int i = 0; i < MAX_VISIBLE; i++) {
            int index = scroll + i;
            if (index >= unlocked) {
                break;
            }
            int rowY = py + (PAD + TITLE_H + i * ROW_H) * s;
            if (mouseY >= rowY && mouseY < rowY + (ROW_H - 2) * s) {
                return index;
            }
        }
        return -1;
    }

    private static int panelWidth(int s) {
        return (PAD * 2 + 9 * SLOT) * s;
    }

    private static int panelHeight(int s) {
        return (PAD * 2 + TITLE_H + MAX_VISIBLE * ROW_H + 10) * s;
    }

    private static int panelX(int width, int s) {
        return (width - panelWidth(s)) / 2;
    }

    private static int panelY(int height, int s) {
        return (height - panelHeight(s)) / 2;
    }
}
