package com.minecraft.world;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.entity.StatusEffect;
import com.minecraft.entity.mob.Pillager;
import com.minecraft.entity.mob.Vindicator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A village raid: three escalating waves of illagers spawned just outside the
 * village. The next wave starts only once the current one is wiped out. Clearing
 * all three grants the triggering player Hero of the Village; losing every
 * villager abandons the village. Title text for the HUD is exposed one line at
 * a time via {@link #pollMessage()}.
 */
public class Raid {

    /** Hero of the Village reward duration (40 minutes at 20 TPS). */
    public static final int HERO_DURATION = 48000;
    private static final int TOTAL_WAVES = 3;
    private static final int WAVE_GAP_TICKS = 60;

    private final Player player;
    private final Random random;

    private int wave;
    private final List<Mob> waveMobs = new ArrayList<>();
    private int gap;
    private boolean finished;
    private boolean victory;
    private final List<String> messages = new ArrayList<>();

    public Raid(Player player, long seed) {
        this.player = player;
        this.random = new Random(seed ^ 0xBADC0DEL);
        messages.add("A raid has begun!");
        gap = WAVE_GAP_TICKS;
    }

    public boolean isFinished() {
        return finished;
    }

    public boolean wasVictory() {
        return victory;
    }

    public int currentWave() {
        return wave;
    }

    /** Returns the next queued title line, or null. One-shot (consumed). */
    public String pollMessage() {
        return messages.isEmpty() ? null : messages.remove(0);
    }

    public void tick(World world, VillageData village) {
        if (finished) {
            return;
        }
        // Defeat: the raid wiped out the village.
        if (village.livingVillagers() == 0 && !village.villagers.isEmpty()) {
            finished = true;
            victory = false;
            messages.add("Defeat");
            return;
        }
        waveMobs.removeIf(m -> m.removed || m.health <= 0);
        if (!waveMobs.isEmpty()) {
            return; // wave still in progress
        }
        if (gap > 0) {
            gap--;
            return;
        }
        if (wave >= TOTAL_WAVES) {
            // All waves cleared.
            finished = true;
            victory = true;
            messages.add("Victory!");
            if (player != null) {
                player.addEffect(StatusEffect.HERO_OF_VILLAGE, HERO_DURATION);
            }
            return;
        }
        spawnWave(world, village, ++wave);
        messages.add("Wave " + wave + "/" + TOTAL_WAVES);
        gap = WAVE_GAP_TICKS;
    }

    private void spawnWave(World world, VillageData village, int waveNumber) {
        int pillagers;
        int vindicators;
        switch (waveNumber) {
            case 1 -> {
                pillagers = 3;
                vindicators = 0;
            }
            case 2 -> {
                pillagers = 4;
                vindicators = 1; // substitute for the Ravager
            }
            default -> {
                pillagers = 5;
                vindicators = 1;
            }
        }
        double angle = random.nextDouble() * Math.PI * 2;
        double dist = 32 + random.nextDouble() * 16; // 32..48 from centre
        int sx = village.centerX + (int) Math.round(Math.sin(angle) * dist);
        int sz = village.centerZ + (int) Math.round(Math.cos(angle) * dist);
        int sy = world.topSolidY(sx, sz);
        if (sy < 1) {
            sy = village.centerY;
        }
        for (int i = 0; i < pillagers; i++) {
            spawn(world, new Pillager(world, sx + jitter(), sy + 1, sz + jitter()));
        }
        for (int i = 0; i < vindicators; i++) {
            spawn(world, new Vindicator(world, sx + jitter(), sy + 1, sz + jitter()));
        }
    }

    private double jitter() {
        return random.nextInt(5) - 2 + 0.5;
    }

    private void spawn(World world, Mob mob) {
        world.spawnMob(mob);
        waveMobs.add(mob);
    }
}
