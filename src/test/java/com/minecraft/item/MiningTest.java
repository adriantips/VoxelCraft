package com.minecraft.item;

import com.minecraft.block.Block;
import com.minecraft.world.BlockRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MiningTest {

    private static final Block STONE = BlockRegistry.get(BlockRegistry.STONE);
    private static final Block DIRT = BlockRegistry.get(BlockRegistry.DIRT);
    private static final Block DIAMOND_ORE = BlockRegistry.get(BlockRegistry.DIAMOND_ORE);
    private static final Block BEDROCK = BlockRegistry.get(BlockRegistry.BEDROCK);

    @Test
    void dirtIsAlwaysHarvestable() {
        assertTrue(Mining.canHarvest(DIRT, ItemStack.empty()));
        assertTrue(Mining.canHarvest(DIRT, new ItemStack(ItemRegistry.WOODEN_PICKAXE, 1)));
    }

    @Test
    void stoneNeedsAPickaxeToDrop() {
        assertFalse(Mining.canHarvest(STONE, ItemStack.empty()));
        assertFalse(Mining.canHarvest(STONE, new ItemStack(ItemRegistry.WOODEN_AXE, 1)));
        assertTrue(Mining.canHarvest(STONE, new ItemStack(ItemRegistry.WOODEN_PICKAXE, 1)));
    }

    @Test
    void diamondOreNeedsIronOrBetter() {
        assertFalse(Mining.canHarvest(DIAMOND_ORE, new ItemStack(ItemRegistry.STONE_PICKAXE, 1)));
        assertFalse(Mining.canHarvest(DIAMOND_ORE, new ItemStack(ItemRegistry.GOLD_PICKAXE, 1)));
        assertTrue(Mining.canHarvest(DIAMOND_ORE, new ItemStack(ItemRegistry.IRON_PICKAXE, 1)));
        assertTrue(Mining.canHarvest(DIAMOND_ORE, new ItemStack(ItemRegistry.DIAMOND_PICKAXE, 1)));
    }

    @Test
    void bareHandedStoneTakesOneHundredFiftyTicks() {
        // hardness 1.5, no harvest -> 1 / 1.5 / 100.
        double perTick = Mining.progressPerTick(STONE, ItemStack.empty());
        assertEquals(1.0 / 150.0, perTick, 1e-9);
    }

    @Test
    void woodenPickaxeSpeedsUpStone() {
        // speed 2, hardness 1.5, harvestable -> 2 / 1.5 / 30 = 22.5 ticks.
        double perTick = Mining.progressPerTick(STONE, new ItemStack(ItemRegistry.WOODEN_PICKAXE, 1));
        assertEquals(2.0 / 1.5 / 30.0, perTick, 1e-9);
        // A diamond pickaxe is four times faster than wood.
        double diamond = Mining.progressPerTick(STONE, new ItemStack(ItemRegistry.DIAMOND_PICKAXE, 1));
        assertEquals(perTick * 4, diamond, 1e-9);
    }

    @Test
    void wrongToolGetsNoSpeedBonus() {
        double axe = Mining.progressPerTick(STONE, new ItemStack(ItemRegistry.DIAMOND_AXE, 1));
        double hand = Mining.progressPerTick(STONE, ItemStack.empty());
        assertEquals(hand, axe, 1e-9);
    }

    @Test
    void bedrockNeverBreaks() {
        assertEquals(0, Mining.progressPerTick(BEDROCK, new ItemStack(ItemRegistry.DIAMOND_PICKAXE, 1)));
        assertTrue(BEDROCK.unbreakable());
    }

    @Test
    void toolsWearOutAndBreak() {
        ItemStack pick = new ItemStack(ItemRegistry.GOLD_PICKAXE, 1);
        // Gold durability is 32: 31 uses survive, the 32nd breaks it.
        for (int i = 0; i < 31; i++) {
            assertFalse(pick.addDamage(Mining.durabilityCost(pick)));
        }
        assertTrue(pick.addDamage(Mining.durabilityCost(pick)));
        assertTrue(pick.isEmpty());
    }

    @Test
    void durabilityCostsByToolType() {
        assertEquals(1, Mining.durabilityCost(new ItemStack(ItemRegistry.IRON_PICKAXE, 1)));
        assertEquals(2, Mining.durabilityCost(new ItemStack(ItemRegistry.IRON_SWORD, 1)));
        assertEquals(0, Mining.durabilityCost(new ItemStack(ItemRegistry.IRON_HOE, 1)));
        assertEquals(0, Mining.durabilityCost(new ItemStack(BlockRegistry.DIRT, 1)));
        assertEquals(0, Mining.durabilityCost(ItemStack.empty()));
    }

    @Test
    void damagedToolsDoNotStack() {
        ItemStack a = new ItemStack(ItemRegistry.IRON_PICKAXE, 1);
        a.addDamage(1);
        assertFalse(a.canStackWith(new ItemStack(ItemRegistry.IRON_PICKAXE, 1)));
        assertEquals(1, a.maxStack());
        assertEquals(64, new ItemStack(BlockRegistry.STONE, 1).maxStack());
    }
}
