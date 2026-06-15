package com.minecraft.village;

import com.minecraft.world.BlockRegistry;

/**
 * Villager job, each bound to a workstation block. An UNEMPLOYED villager has
 * no workstation and wanders; on world load the village assigns one job per
 * workstation block found inside its bounds.
 */
public enum VillagerProfession {
    UNEMPLOYED(0),
    FARMER(BlockRegistry.COMPOSTER),
    LIBRARIAN(BlockRegistry.LECTERN),
    BLACKSMITH(BlockRegistry.BLAST_FURNACE),
    BUTCHER(BlockRegistry.SMOKER),
    CLERIC(BlockRegistry.BREWING_STAND);

    /** Block id of this profession's workstation (0 for UNEMPLOYED). */
    public final int workstationBlock;

    VillagerProfession(int workstationBlock) {
        this.workstationBlock = workstationBlock;
    }

    /** The profession claimed by a given workstation block, or null. */
    public static VillagerProfession forWorkstation(int blockId) {
        if (blockId == 0) {
            return null;
        }
        for (VillagerProfession p : values()) {
            if (p.workstationBlock == blockId) {
                return p;
            }
        }
        return null;
    }
}
