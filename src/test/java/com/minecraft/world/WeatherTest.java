package com.minecraft.world;

import com.minecraft.entity.Player;
import com.minecraft.entity.mob.Cow;
import com.minecraft.entity.mob.Creeper;
import com.minecraft.entity.mob.Pig;
import com.minecraft.entity.mob.ZombiePigman;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeatherTest {

    private static World flatWorld() {
        World world = new World(42L);
        // A small stone platform so strikes have ground and sky access.
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                world.setBlock(x, 0, z, BlockRegistry.STONE);
            }
        }
        return world;
    }

    @Test
    void rainStrengthLerpsTowardTarget() {
        World world = flatWorld();
        world.setWeather(WeatherState.RAIN);
        assertEquals(WeatherState.RAIN, world.weatherState());
        assertEquals(6000, world.weatherDuration());
        for (int i = 0; i < 100; i++) {
            world.tickWeather(List.of(), true);
        }
        assertEquals(1.0f, world.rainStrength(), 1e-4, "rain ramps to full");

        world.setWeather(WeatherState.CLEAR);
        for (int i = 0; i < 100; i++) {
            world.tickWeather(List.of(), true);
        }
        assertEquals(0.0f, world.rainStrength(), 1e-4, "rain fades to nothing");
    }

    @Test
    void thunderRaisesThunderStrength() {
        World world = flatWorld();
        world.setWeather(WeatherState.THUNDER);
        for (int i = 0; i < 100; i++) {
            world.tickWeather(List.of(), true);
        }
        assertEquals(1.0f, world.rainStrength(), 1e-4);
        assertEquals(1.0f, world.thunderStrength(), 1e-4);
    }

    @Test
    void weatherRollsAFreshSpellWhenDurationExpires() {
        World world = flatWorld();
        world.setWeatherPersisted(WeatherState.CLEAR, 1);
        world.tickWeather(List.of(), true); // duration hits 0 -> roll
        assertTrue(world.weatherDuration() >= 3600,
                "a new spell sets a duration of at least the thunder minimum");
    }

    @Test
    void nonAuthoritativeTickNeverRollsWeather() {
        World world = flatWorld();
        world.setWeatherPersisted(WeatherState.RAIN, 1);
        for (int i = 0; i < 50; i++) {
            world.tickWeather(List.of(), false);
        }
        assertEquals(WeatherState.RAIN, world.weatherState(), "client side never re-rolls");
    }

    @Test
    void lightningIgnitesNearbyMob() {
        World world = flatWorld();
        Cow cow = new Cow(world, 0.5, 1, 0.5);
        world.spawnMob(cow);
        world.strikeLightningAt(0, 0);
        assertTrue(cow.fireTicks > 0, "a struck mob catches fire");
    }

    @Test
    void lightningTurnsPigIntoZombiePigman() {
        World world = flatWorld();
        Pig pig = new Pig(world, 0.5, 1, 0.5);
        world.spawnMob(pig);
        world.strikeLightningAt(0, 0);
        assertTrue(pig.removed, "the original pig is removed");
        assertTrue(world.mobs().stream().anyMatch(m -> m instanceof ZombiePigman),
                "a zombie pigman replaces it");
    }

    @Test
    void lightningChargesCreeper() {
        World world = flatWorld();
        Creeper creeper = new Creeper(world, 0.5, 1, 0.5);
        world.spawnMob(creeper);
        world.strikeLightningAt(0, 0);
        assertEquals(2, creeper.chargedMultiplier, "a struck creeper is charged");
        assertTrue(creeper.fireTicks > 0);
    }

    @Test
    void lightningBoltExpiresAfterLifetime() {
        World world = flatWorld();
        world.strikeLightningAt(0, 0);
        assertEquals(1, world.lightningBolts().size());
        for (int i = 0; i < LightningBolt.LIFETIME; i++) {
            world.tickWeather(List.of(), true);
        }
        assertTrue(world.lightningBolts().isEmpty(), "bolts age out after their lifetime");
    }

    @Test
    void fireDealsDamageOverTime() {
        World world = flatWorld();
        Cow cow = new Cow(world, 0.5, 1, 0.5);
        world.spawnMob(cow);
        Player player = new Player(world);
        player.setPosition(0.5, 1, 5.5);
        int before = cow.health;
        cow.ignite(40);
        cow.tick(player); // 40 % 20 == 0 -> one tick of burn damage
        assertTrue(cow.health < before, "burning hurts the mob");
    }

    @Test
    void weatherSurvivesSaveLoad(@TempDir File dir) {
        SaveLoad save = new SaveLoad(dir);
        World world = new World(777L);
        world.setWeather(WeatherState.THUNDER);
        Player player = new Player(world);
        player.setPosition(8.5, 70, 8.5);
        save.saveLevel(777L, 8.5, 8.5, player, Map.of(Dimension.OVERWORLD, world));

        SaveLoad.LevelData data = save.loadLevel();
        assertEquals(WeatherState.THUNDER.ordinal(), data.weatherState);
        assertEquals(6000, data.weatherDuration);
    }

    @Test
    void weatherDoesNotTickInDimensionsWithoutSky() {
        World nether = new World(1L, Dimension.NETHER);
        nether.setWeather(WeatherState.RAIN);
        nether.tickWeather(List.of(), true);
        assertEquals(0f, nether.rainStrength(), "no rain underground");
        assertFalse(nether.dimension.hasSky);
    }
}
