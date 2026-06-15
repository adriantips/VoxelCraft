package com.minecraft.village;

import com.minecraft.item.ItemRegistry;

/**
 * One villager trade: up to two input stacks exchanged for one output stack,
 * with a usage budget that depletes as the player trades and refills when the
 * villager restocks. Emerald inputs are discounted by reputation / Hero of the
 * Village; other inputs are never discounted.
 */
public class TradeOffer {

    public final int inputId;
    public final int inputCount;
    /** Second input id, or 0 when the trade has a single input. */
    public final int input2Id;
    public final int input2Count;
    public final int outputId;
    public final int outputCount;
    public final int maxUses;

    /** Times this trade has been used since the last restock. */
    public int uses;

    public TradeOffer(int inputId, int inputCount, int outputId, int outputCount) {
        this(inputId, inputCount, 0, 0, outputId, outputCount, 12);
    }

    public TradeOffer(int inputId, int inputCount, int input2Id, int input2Count,
                      int outputId, int outputCount, int maxUses) {
        this.inputId = inputId;
        this.inputCount = inputCount;
        this.input2Id = input2Id;
        this.input2Count = input2Count;
        this.outputId = outputId;
        this.outputCount = outputCount;
        this.maxUses = maxUses;
    }

    /** A second-input convenience builder (e.g. emerald + book → enchanted book). */
    public static TradeOffer dual(int in1, int c1, int in2, int c2, int out, int outCount) {
        return new TradeOffer(in1, c1, in2, c2, out, outCount, 12);
    }

    public boolean available() {
        return uses < maxUses;
    }

    /** Discount fraction in [0,1] applied only to emerald inputs. */
    public int effectiveInputCount(double discount) {
        return discounted(inputId, inputCount, discount);
    }

    public int effectiveInput2Count(double discount) {
        return discounted(input2Id, input2Count, discount);
    }

    private static int discounted(int id, int count, double discount) {
        if (id != ItemRegistry.EMERALD || discount <= 0) {
            return count;
        }
        return Math.max(1, (int) Math.floor(count * (1.0 - discount)));
    }
}
