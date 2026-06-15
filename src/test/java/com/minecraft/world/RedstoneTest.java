package com.minecraft.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RedstoneTest {

    /** Places a lever (on) feeding a straight run of wire along +X at y=11. */
    private World wireRun(int length) {
        World world = new World(0L);
        world.setBlock(0, 11, 0, BlockRegistry.LEVER);
        world.setMeta(0, 11, 0, 1); // lever on
        for (int x = 1; x <= length; x++) {
            world.setBlock(x, 11, 0, BlockRegistry.REDSTONE_WIRE);
        }
        return world;
    }

    @Test
    void wireLosesOneLevelPerBlockFromASource() {
        World world = wireRun(3);
        world.tickRedstone();
        assertEquals(15, world.getMeta(1, 11, 0), "dust next to the lever is fully powered");
        assertEquals(14, world.getMeta(2, 11, 0));
        assertEquals(13, world.getMeta(3, 11, 0));
    }

    @Test
    void signalDiesAfterFifteenBlocks() {
        World world = wireRun(16);
        world.tickRedstone();
        assertEquals(1, world.getMeta(15, 11, 0), "level 1 survives at fifteen blocks");
        assertEquals(0, world.getMeta(16, 11, 0), "the sixteenth block is unpowered");
    }

    @Test
    void leverOffLeavesWireDark() {
        World world = wireRun(3);
        world.setMeta(0, 11, 0, 0); // lever off
        world.tickRedstone();
        assertEquals(0, world.getMeta(1, 11, 0));
        assertEquals(0, world.getMeta(3, 11, 0));
    }

    @Test
    void blockOfRedstoneIsAConstantSource() {
        World world = new World(0L);
        world.setBlock(0, 11, 0, BlockRegistry.REDSTONE_BLOCK);
        world.setBlock(1, 11, 0, BlockRegistry.REDSTONE_WIRE);
        world.setBlock(2, 11, 0, BlockRegistry.REDSTONE_WIRE);
        world.tickRedstone();
        assertEquals(15, world.getMeta(1, 11, 0));
        assertEquals(14, world.getMeta(2, 11, 0));
    }

    @Test
    void redstoneTorchLightsOnUnpoweredBlockAndInvertsWhenPowered() {
        World world = new World(0L);
        // A torch standing on a bare stone block stays lit.
        world.setBlock(5, 10, 0, BlockRegistry.STONE);
        world.setBlock(5, 11, 0, BlockRegistry.REDSTONE_TORCH);
        world.tickRedstone();
        assertEquals(BlockRegistry.REDSTONE_TORCH, world.getBlockId(5, 11, 0),
                "torch on an unpowered block is lit");

        // Power the support block with an adjacent block of redstone: the torch
        // (a NOT gate) switches off.
        world.setBlock(6, 10, 0, BlockRegistry.REDSTONE_BLOCK);
        world.tickRedstone();
        assertEquals(BlockRegistry.REDSTONE_TORCH_OFF, world.getBlockId(5, 11, 0),
                "torch turns off once its support block is powered");

        // Remove the power: it comes back on.
        world.setBlock(6, 10, 0, BlockRegistry.AIR);
        world.tickRedstone();
        assertEquals(BlockRegistry.REDSTONE_TORCH, world.getBlockId(5, 11, 0),
                "torch relights when the block is no longer powered");
    }

    @Test
    void pressedButtonPulsesThenReleases() {
        World world = new World(0L);
        world.setBlock(0, 11, 0, BlockRegistry.STONE_BUTTON);
        world.setBlock(1, 11, 0, BlockRegistry.REDSTONE_WIRE);
        world.setMeta(0, 11, 0, RedstoneEngine.BUTTON_TICKS); // press

        world.tickRedstone();
        assertEquals(15, world.getMeta(1, 11, 0), "the pressed button powers adjacent dust");

        for (int i = 0; i < RedstoneEngine.BUTTON_TICKS; i++) {
            world.tickRedstone();
        }
        assertEquals(0, world.getMeta(1, 11, 0), "the wire goes dark after the button releases");
    }

    @Test
    void lampLightsWhilePoweredAndGoesOutAfterward() {
        World world = new World(0L);
        world.setBlock(0, 11, 0, BlockRegistry.REDSTONE_BLOCK);
        world.setBlock(1, 11, 0, BlockRegistry.REDSTONE_LAMP);
        world.tickRedstone();
        assertEquals(BlockRegistry.REDSTONE_LAMP_LIT, world.getBlockId(1, 11, 0),
                "lamp lights next to a source");

        world.setBlock(0, 11, 0, BlockRegistry.AIR);
        world.tickRedstone();
        assertEquals(BlockRegistry.REDSTONE_LAMP, world.getBlockId(1, 11, 0),
                "lamp goes dark when the source is removed");
    }

    @Test
    void commandBlockFiresOnceOnRisingPowerEdge() {
        World world = new World(0L);
        world.setBlock(1, 11, 0, BlockRegistry.COMMAND_BLOCK);
        world.setCommandBlockCommand(1, 11, 0, "gamemode creative");
        world.setBlock(0, 11, 0, BlockRegistry.LEVER);

        // Lever off: no activation.
        world.tickRedstone();
        assertTrue(world.drainCommandActivations().isEmpty(), "unpowered block does not fire");

        // Lever on: fires exactly once on the edge.
        world.setMeta(0, 11, 0, 1);
        world.tickRedstone();
        assertEquals(java.util.List.of("gamemode creative"), world.drainCommandActivations());

        // Held high: no re-trigger.
        world.tickRedstone();
        assertTrue(world.drainCommandActivations().isEmpty(), "a held signal does not re-fire");

        // Falling then rising again fires once more.
        world.setMeta(0, 11, 0, 0);
        world.tickRedstone();
        world.setMeta(0, 11, 0, 1);
        world.tickRedstone();
        assertEquals(1, world.drainCommandActivations().size(), "a new rising edge fires again");
    }

    @Test
    void breakingACommandBlockForgetsItsCommand() {
        World world = new World(0L);
        world.setBlock(1, 11, 0, BlockRegistry.COMMAND_BLOCK);
        world.setCommandBlockCommand(1, 11, 0, "give stone");
        assertEquals("give stone", world.commandBlockCommand(1, 11, 0));
        world.setBlock(1, 11, 0, BlockRegistry.AIR);
        assertEquals("", world.commandBlockCommand(1, 11, 0));
    }

    @Test
    void wireThroughLampLightsFromADistantLever() {
        World world = wireRun(2); // lever at 0, wire at 1 and 2
        world.setBlock(3, 11, 0, BlockRegistry.REDSTONE_LAMP);
        world.tickRedstone();
        assertTrue(world.getMeta(2, 11, 0) > 0, "wire carries the lever's signal");
        assertEquals(BlockRegistry.REDSTONE_LAMP_LIT, world.getBlockId(3, 11, 0),
                "lamp at the end of the wire lights");
    }
}
