package com.minecraft.block;

import com.minecraft.item.ItemStack;
import com.minecraft.item.Smelting;

/**
 * Per-furnace state: the three slots plus burn and cook progress. Beta
 * semantics: fuel is only ignited when something can smelt, but once lit it
 * burns down whether or not smelting continues, and cook progress resets
 * when the fire is out or the input is gone.
 */
public class FurnaceEntity {

    public ItemStack input = ItemStack.empty();
    public ItemStack fuel = ItemStack.empty();
    public ItemStack output = ItemStack.empty();

    /** Ticks of burn left on the current fuel. */
    public int burnTime;
    /** What the current fuel started at; drives the flame indicator. */
    public int fuelTotal;
    /** Smelt progress 0..SMELT_TICKS on the current input item. */
    public int cookTime;

    public boolean burning() {
        return burnTime > 0;
    }

    /**
     * Advances the furnace one game tick.
     *
     * @return true when the lit state changed and the block needs swapping
     */
    public boolean tick() {
        boolean wasBurning = burning();
        if (burnTime > 0) {
            burnTime--;
        }
        if (!burning() && canSmelt()) {
            int ticks = Smelting.fuelTicks(fuel.id());
            if (ticks > 0) {
                burnTime = ticks;
                fuelTotal = ticks;
                fuel.shrink(1);
                if (fuel.isEmpty()) {
                    fuel = ItemStack.empty();
                }
            }
        }
        if (burning() && canSmelt()) {
            cookTime++;
            if (cookTime >= Smelting.SMELT_TICKS) {
                cookTime = 0;
                smelt();
            }
        } else {
            cookTime = 0;
        }
        return wasBurning != burning();
    }

    /** True when the input has a recipe and the output slot has room for it. */
    private boolean canSmelt() {
        if (input.isEmpty()) {
            return false;
        }
        int result = Smelting.result(input.id());
        if (result == 0) {
            return false;
        }
        if (output.isEmpty()) {
            return true;
        }
        return output.id() == result && output.count() < output.maxStack();
    }

    private void smelt() {
        int result = Smelting.result(input.id());
        if (output.isEmpty()) {
            output = new ItemStack(result, 1);
        } else {
            output.grow(1);
        }
        input.shrink(1);
        if (input.isEmpty()) {
            input = ItemStack.empty();
        }
    }
}
