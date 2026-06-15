package com.minecraft.village;

/** Trade pricing helpers shared by the trade screen and tests. */
public final class Trades {

    /** Hero of the Village reduces every emerald price by this fraction. */
    public static final double HERO_DISCOUNT = 0.30;
    /** Combined discount is never allowed past this fraction. */
    public static final double MAX_DISCOUNT = 0.75;

    private Trades() {
    }

    /** Reputation tier: 25% at >=30, 10% at >=10, none below. */
    public static double reputationDiscount(int reputation) {
        if (reputation >= 30) {
            return 0.25;
        }
        return reputation >= 10 ? 0.10 : 0.0;
    }

    /** Combined, capped discount from reputation and the Hero effect. */
    public static double discount(int reputation, boolean hero) {
        double d = reputationDiscount(reputation);
        if (hero) {
            d += HERO_DISCOUNT;
        }
        return Math.min(MAX_DISCOUNT, d);
    }
}
