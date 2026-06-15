package com.minecraft.village;

import com.minecraft.entity.mob.Villager;
import com.minecraft.item.Inventory;
import com.minecraft.item.ItemRegistry;
import com.minecraft.world.World;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Trade pricing, discounts, use depletion, restock and reputation. */
class TradeMechanicsTest {

    @Test
    void emeraldDiscountAppliesOnlyToEmeraldInputs() {
        // Emerald x4 -> something: at 25% discount becomes 3.
        TradeOffer buy = new TradeOffer(ItemRegistry.EMERALD, 4, ItemRegistry.LAPIS, 1);
        assertEquals(4, buy.effectiveInputCount(0.0));
        assertEquals(3, buy.effectiveInputCount(0.25));
        assertEquals(1, buy.effectiveInputCount(0.95), "discount floors at 1 emerald");

        // Wheat x20 -> emerald: never discounted (input is not emerald).
        TradeOffer sell = new TradeOffer(ItemRegistry.WHEAT, 20, ItemRegistry.EMERALD, 1);
        assertEquals(20, sell.effectiveInputCount(0.5));
    }

    @Test
    void reputationAndHeroDiscountTiers() {
        assertEquals(0.0, Trades.discount(0, false));
        assertEquals(0.10, Trades.discount(10, false), 1e-9);
        assertEquals(0.25, Trades.discount(30, false), 1e-9);
        // Hero stacks on top of reputation, capped at 0.75.
        assertEquals(0.55, Trades.discount(30, true), 1e-9);
        assertEquals(0.30, Trades.discount(0, true), 1e-9);
    }

    @Test
    void usesDepleteAndRestockRefills() {
        TradeOffer offer = new TradeOffer(ItemRegistry.WHEAT, 20, ItemRegistry.EMERALD, 1);
        assertTrue(offer.available());
        for (int i = 0; i < offer.maxUses; i++) {
            assertTrue(offer.available());
            offer.uses++;
        }
        assertFalse(offer.available(), "exhausted after maxUses");
        offer.uses = 0;
        assertTrue(offer.available());
    }

    @Test
    void tradingRaisesReputationAndUnlocksTrades() {
        World world = new World(1L);
        Villager farmer = new Villager(world, 0, 64, 0, VillagerProfession.FARMER);
        int startUnlocked = farmer.unlockedCount();
        assertTrue(startUnlocked >= 1);
        List<TradeOffer> trades = farmer.trades();
        // Trade enough to gain reputation and unlock another offer.
        for (int i = 0; i < 4; i++) {
            farmer.onTraded(trades.get(0));
        }
        assertTrue(farmer.reputation() >= 4);
        assertTrue(farmer.unlockedCount() > startUnlocked, "more trades unlock with use");
    }

    @Test
    void simulatedTradeMovesItems() {
        World world = new World(2L);
        Villager farmer = new Villager(world, 0, 64, 0, VillagerProfession.FARMER);
        // Find the wheat -> emerald offer.
        TradeOffer wheatForEmerald = farmer.trades().stream()
                .filter(o -> o.inputId == ItemRegistry.WHEAT && o.outputId == ItemRegistry.EMERALD)
                .findFirst().orElseThrow();
        Inventory inv = new Inventory();
        inv.add(ItemRegistry.WHEAT, 40);

        int need = wheatForEmerald.effectiveInputCount(0.0);
        assertTrue(inv.count(ItemRegistry.WHEAT) >= need);
        inv.remove(ItemRegistry.WHEAT, need);
        inv.add(wheatForEmerald.outputId, wheatForEmerald.outputCount);
        farmer.onTraded(wheatForEmerald);

        assertEquals(40 - need, inv.count(ItemRegistry.WHEAT));
        assertEquals(1, inv.count(ItemRegistry.EMERALD));
        assertEquals(1, wheatForEmerald.uses);
    }
}
