package com.minecraft.village;

import com.minecraft.item.ItemRegistry;
import com.minecraft.world.BlockRegistry;

import java.util.ArrayList;
import java.util.List;

/**
 * The fixed trade tables per profession, mirroring the design spec. Trades are
 * listed in unlock order; a villager exposes a growing prefix of this list as
 * it gains trading experience.
 */
public final class VillagerTrades {

    private static final int E = ItemRegistry.EMERALD;

    private VillagerTrades() {
    }

    public static List<TradeOffer> forProfession(VillagerProfession profession) {
        List<TradeOffer> trades = new ArrayList<>();
        switch (profession) {
            case FARMER -> {
                trades.add(new TradeOffer(ItemRegistry.WHEAT, 20, E, 1));
                trades.add(new TradeOffer(ItemRegistry.POTATO, 26, E, 1));
                trades.add(new TradeOffer(E, 1, ItemRegistry.BREAD, 6));
                trades.add(new TradeOffer(E, 1, ItemRegistry.APPLE, 4));
                trades.add(new TradeOffer(E, 3, ItemRegistry.COOKIE, 18));
                trades.add(new TradeOffer(E, 1, ItemRegistry.CARROT, 8));
            }
            case LIBRARIAN -> {
                trades.add(new TradeOffer(ItemRegistry.PAPER, 24, E, 1));
                trades.add(TradeOffer.dual(E, 1, ItemRegistry.BOOK, 1, ItemRegistry.ENCHANTED_BOOK, 1));
                trades.add(TradeOffer.dual(E, 5, ItemRegistry.BOOK, 1, ItemRegistry.ENCHANTED_BOOK, 1));
                trades.add(new TradeOffer(E, 2, BlockRegistry.BOOKSHELF, 1));
                trades.add(new TradeOffer(E, 4, ItemRegistry.NAME_TAG, 1));
            }
            case BLACKSMITH -> {
                trades.add(new TradeOffer(ItemRegistry.IRON_INGOT, 15, E, 1));
                trades.add(new TradeOffer(E, 3, ItemRegistry.IRON_SWORD, 1));
                trades.add(new TradeOffer(E, 5, ItemRegistry.IRON_CHESTPLATE, 1));
                trades.add(new TradeOffer(E, 8, ItemRegistry.DIAMOND_SWORD, 1));
                trades.add(new TradeOffer(E, 12, ItemRegistry.DIAMOND_CHESTPLATE, 1));
                trades.add(new TradeOffer(ItemRegistry.FLINT, 10, E, 1));
            }
            case BUTCHER -> {
                trades.add(new TradeOffer(ItemRegistry.RAW_BEEF, 14, E, 1));
                trades.add(new TradeOffer(E, 1, ItemRegistry.COOKED_BEEF, 5));
                trades.add(new TradeOffer(ItemRegistry.RAW_CHICKEN, 14, E, 1));
                trades.add(new TradeOffer(E, 1, ItemRegistry.COOKED_CHICKEN, 8));
            }
            case CLERIC -> {
                trades.add(new TradeOffer(ItemRegistry.ROTTEN_FLESH, 32, E, 1));
                trades.add(new TradeOffer(E, 1, ItemRegistry.REDSTONE_DUST, 2));
                trades.add(new TradeOffer(E, 4, ItemRegistry.LAPIS, 1));
                trades.add(new TradeOffer(E, 5, ItemRegistry.ENDER_PEARL, 1));
            }
            default -> {
                // UNEMPLOYED: no trades.
            }
        }
        return trades;
    }
}
