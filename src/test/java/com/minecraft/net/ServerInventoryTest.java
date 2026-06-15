package com.minecraft.net;

import com.minecraft.item.ClickType;
import com.minecraft.item.Inventory;
import com.minecraft.item.ItemStack;
import com.minecraft.world.BlockRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerInventoryTest {

    @Test
    void pickupThenPlaceMovesAStackAuthoritatively() {
        ServerInventory inv = new ServerInventory();
        inv.add(BlockRegistry.STONE, 10);

        List<Integer> changed = inv.applyClick(0, 0, ClickType.PICKUP, ItemStack.empty());
        assertEquals(List.of(0), changed, "only slot 0 changed");
        assertTrue(inv.get(0).isEmpty());
        assertEquals(10, inv.cursor().count(), "the stack is on the cursor");

        changed = inv.applyClick(5, 0, ClickType.PICKUP, inv.cursor());
        assertEquals(List.of(5), changed);
        assertEquals(10, inv.get(5).count(), "placed into slot 5");
        assertTrue(inv.cursor().isEmpty());
    }

    @Test
    void quickMoveHopsHotbarToMainStore() {
        ServerInventory inv = new ServerInventory();
        inv.add(BlockRegistry.STONE, 7); // lands in hotbar slot 0

        List<Integer> changed = inv.applyClick(0, 0, ClickType.QUICK_MOVE, ItemStack.empty());
        assertTrue(inv.get(0).isEmpty(), "the hotbar slot empties");
        assertTrue(changed.contains(0));
        // It should now live somewhere in the main store (slots 9-35).
        int total = 0;
        for (int i = Inventory.HOTBAR_SIZE; i < ServerInventory.SIZE; i++) {
            total += inv.get(i).isEmpty() ? 0 : inv.get(i).count();
        }
        assertEquals(7, total, "the stack moved into the main inventory");
    }

    @Test
    void outOfRangeSlotChangesNothing() {
        ServerInventory inv = new ServerInventory();
        inv.add(BlockRegistry.STONE, 4);
        assertTrue(inv.applyClick(999, 0, ClickType.PICKUP, ItemStack.empty()).isEmpty());
        assertEquals(4, inv.get(0).count(), "inventory untouched by an invalid slot");
    }
}
