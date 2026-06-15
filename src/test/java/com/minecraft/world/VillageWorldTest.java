package com.minecraft.world;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.entity.StatusEffect;
import com.minecraft.entity.mob.IronGolem;
import com.minecraft.entity.mob.Pillager;
import com.minecraft.entity.mob.Villager;
import com.minecraft.entity.mob.Vindicator;
import com.minecraft.village.Village;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** End-to-end village behaviour in a real (headless) world. */
class VillageWorldTest {

    /** A seed + village whose centre biome actually permits a village. */
    private record Found(long seed, Village village) {
    }

    private static Found findVillage() {
        for (long seed = 1; seed < 400; seed++) {
            ChunkGenerator gen = new ChunkGenerator(seed);
            for (int scx = 0; scx < 6; scx++) {
                for (int scz = 0; scz < 6; scz++) {
                    Village v = gen.villageForSuperchunk(scx, scz);
                    if (v != null) {
                        return new Found(seed, v);
                    }
                }
            }
        }
        throw new IllegalStateException("no village found in search space");
    }

    private static int countType(World world, Class<?> type) {
        int n = 0;
        for (Mob mob : world.mobs()) {
            if (type.isInstance(mob)) {
                n++;
            }
        }
        return n;
    }

    @Test
    void villageGeneratesWithInhabitantsAndBlocks() {
        Found found = findVillage();
        World world = new World(found.seed);
        Village layout = found.village;
        world.generateAround(layout.centerX, layout.centerZ, 5, Integer.MAX_VALUE);

        assertFalse(world.villages().isEmpty(), "village registered");
        assertTrue(countType(world, Villager.class) >= 2, "villagers spawned");
        assertTrue(countType(world, IronGolem.class) >= 1, "golem spawned");
        // The well's water source sits at the village centre.
        assertTrue(world.getBlockId(layout.centerX, layout.centerY, layout.centerZ) == BlockRegistry.WATER
                || world.getBlockId(layout.centerX, layout.centerY + 1, layout.centerZ) == BlockRegistry.WATER,
                "well water present near centre");
    }

    @Test
    void badOmenTriggersRaidAndIsConsumed() {
        Found found = findVillage();
        World world = new World(found.seed);
        VillageData village = world.registerVillage(found.village);
        assertFalse(village.villagers.isEmpty());

        Player player = new Player(world);
        player.setPosition(village.centerX + 0.5, village.centerY + 1, village.centerZ + 0.5);
        player.addEffect(StatusEffect.BAD_OMEN, 1000);

        world.tickVillages(List.of(player));
        assertNotNull(village.raid, "raid should start");
        assertFalse(player.hasEffect(StatusEffect.BAD_OMEN), "bad omen consumed");
    }

    @Test
    void raidRunsThreeWavesThenGrantsHero() {
        Found found = findVillage();
        World world = new World(found.seed);
        VillageData village = world.registerVillage(found.village);

        Player player = new Player(world);
        player.setPosition(village.centerX + 0.5, village.centerY + 1, village.centerZ + 0.5);
        player.addEffect(StatusEffect.BAD_OMEN, 1000);

        boolean sawWaveMobs = false;
        for (int tick = 0; tick < 4000 && (village.raid != null || tick == 0); tick++) {
            world.tickVillages(List.of(player));
            // Instantly defeat each wave so the raid advances quickly.
            for (Mob mob : world.mobs()) {
                if (mob instanceof Pillager || mob instanceof Vindicator) {
                    sawWaveMobs = true;
                    mob.health = 0;
                    mob.removed = true;
                }
            }
            // Keep at least one villager alive so the raid is not lost.
            if (!village.villagers.isEmpty()) {
                village.villagers.get(0).health = 20;
                village.villagers.get(0).removed = false;
            }
        }
        assertTrue(sawWaveMobs, "raid waves spawned illagers");
        assertTrue(player.hasEffect(StatusEffect.HERO_OF_VILLAGE), "victory grants Hero of the Village");
    }

    @Test
    void villagesPersistAcrossSaveAndLoad(@TempDir Path dir) {
        Found found = findVillage();
        World world = new World(found.seed);
        VillageData village = world.registerVillage(found.village);
        int villagerCount = village.livingVillagers();
        assertTrue(villagerCount >= 2);

        SaveLoad saveLoad = new SaveLoad(new File(dir.toFile(), "world"));
        Player player = new Player(world);
        Map<Dimension, World> worlds = new EnumMap<>(Dimension.class);
        worlds.put(Dimension.OVERWORLD, world);
        saveLoad.saveLevel(found.seed, 8, 8, player, worlds);

        // Reload into a fresh world.
        World reloaded = new World(found.seed);
        SaveLoad.LevelData level = saveLoad.loadLevel();
        assertNotNull(level);
        saveLoad.applyVillages(level.villages, reloaded);

        assertFalse(reloaded.villages().isEmpty(), "village restored");
        assertTrue(countType(reloaded, Villager.class) >= 2, "villagers respawned");
    }
}
