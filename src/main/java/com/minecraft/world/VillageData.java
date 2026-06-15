package com.minecraft.world;

import com.minecraft.entity.mob.IronGolem;
import com.minecraft.entity.mob.Villager;
import com.minecraft.util.BlockPos;
import com.minecraft.village.Village;

import java.util.ArrayList;
import java.util.List;

/**
 * Runtime state for one village: its bounds, the live villager/golem entities,
 * bed and loot bookkeeping, and any in-progress raid. Created when a village's
 * centre chunk first generates (or restored from the save) and ticked by the
 * {@link World} that owns it.
 */
public class VillageData {

    /** Golem auto-respawn needs this many villagers and a 10-minute cooldown. */
    public static final int GOLEM_VILLAGER_THRESHOLD = 10;
    public static final int GOLEM_RESPAWN_COOLDOWN = 12000;

    public final int superchunkX;
    public final int superchunkZ;
    public int centerX;
    public int centerY;
    public int centerZ;
    public int radius;

    public final List<Villager> villagers = new ArrayList<>();
    public IronGolem golem;
    private int golemCooldown;

    public final List<BlockPos> beds = new ArrayList<>();
    public final List<int[]> workstations = new ArrayList<>();   // {x, y, z, blockId}
    public int[] chestPos;                  // {x, y, z} or null
    public boolean chestLooted;

    /** True once all villagers have died during a raid; villagers never return. */
    public boolean abandoned;
    /** The active raid, or null. */
    public Raid raid;

    public VillageData(int superchunkX, int superchunkZ) {
        this.superchunkX = superchunkX;
        this.superchunkZ = superchunkZ;
    }

    /** Copies static layout data (centre, bounds, beds, chest) from a layout. */
    public void copyLayout(Village village) {
        this.centerX = village.centerX;
        this.centerY = village.centerY;
        this.centerZ = village.centerZ;
        this.radius = village.radius;
        this.beds.clear();
        this.beds.addAll(village.beds);
        this.workstations.clear();
        this.workstations.addAll(village.workstations);
        this.chestPos = village.chestPos;
    }

    public boolean contains(double x, double z) {
        double dx = x - centerX;
        double dz = z - centerZ;
        return dx * dx + dz * dz <= (double) radius * radius;
    }

    public boolean withinTriggerRange(double x, double z) {
        double dx = x - centerX;
        double dz = z - centerZ;
        return dx * dx + dz * dz <= 64.0 * 64.0; // within 64 blocks of the centre
    }

    public int livingVillagers() {
        int n = 0;
        for (Villager v : villagers) {
            if (v.health > 0 && !v.removed) {
                n++;
            }
        }
        return n;
    }

    /** Per-tick upkeep: prune the dead, respawn the golem, advance any raid. */
    public void tick(World world) {
        villagers.removeIf(v -> v.removed);
        if (golem != null && golem.removed) {
            golem = null;
        }
        // Lowest player reputation in the village drives golem aggression.
        int worstRep = 100;
        for (Villager v : villagers) {
            worstRep = Math.min(worstRep, v.reputation());
        }
        if (golem != null) {
            golem.hostileToPlayer = worstRep < -15;
        }

        if (golemCooldown > 0) {
            golemCooldown--;
        }
        maybeRespawnGolem(world);

        if (raid != null) {
            raid.tick(world, this);
            if (raid.isFinished()) {
                raid = null;
            }
        }
        if (!abandoned && !villagers.isEmpty() && livingVillagers() == 0
                && raid != null) {
            abandoned = true;
        }
    }

    private void maybeRespawnGolem(World world) {
        if (golem != null || abandoned || livingVillagers() < GOLEM_VILLAGER_THRESHOLD) {
            return;
        }
        if (golemCooldown > 0) {
            return;
        }
        // Only respawn when no golem patrols within 16 blocks of the centre.
        for (com.minecraft.entity.Mob mob : world.mobs()) {
            if (mob instanceof IronGolem && mob.health > 0) {
                double dx = mob.x - centerX;
                double dz = mob.z - centerZ;
                if (dx * dx + dz * dz < 16 * 16) {
                    return;
                }
            }
        }
        int gy = world.topSolidY(centerX + 3, centerZ);
        IronGolem fresh = new IronGolem(world, centerX + 3.5, gy + 1, centerZ + 0.5);
        fresh.villageCenter = new BlockPos(centerX, centerY, centerZ);
        world.spawnMob(fresh);
        golem = fresh;
        golemCooldown = GOLEM_RESPAWN_COOLDOWN;
    }

    public void startGolemCooldown() {
        golemCooldown = GOLEM_RESPAWN_COOLDOWN;
    }
}
