package com.minecraft.entity;

import com.minecraft.entity.mob.Chicken;
import com.minecraft.entity.mob.Cow;
import com.minecraft.entity.mob.Creeper;
import com.minecraft.entity.mob.Pig;
import com.minecraft.entity.mob.Sheep;
import com.minecraft.entity.mob.Skeleton;
import com.minecraft.entity.mob.Slime;
import com.minecraft.entity.mob.Spider;
import com.minecraft.entity.mob.Zombie;
import com.minecraft.entity.mob.ZombiePigman;
import com.minecraft.block.Block;
import com.minecraft.util.MathUtil;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.Dimension;
import com.minecraft.world.World;

import java.util.Random;

/**
 * Natural spawning around the player: hostiles at night, pigs on grass by
 * day, both capped. Far-away or unloaded-chunk mobs despawn.
 */
public class SpawnManager {

    public static final int HOSTILE_CAP = 12;
    public static final int PASSIVE_CAP = 8;
    /** Mobs farther than this from the player despawn. */
    public static final double DESPAWN_DISTANCE = 56;
    public static final double MIN_SPAWN_DISTANCE = 20;
    public static final double MAX_SPAWN_DISTANCE = 44;
    /** Hostiles spawn below, passives above, this sky brightness. */
    public static final float NIGHT_THRESHOLD = 0.3f;

    private final Random random;
    private int cooldown;

    public SpawnManager(long seed) {
        this.random = new Random(seed);
    }

    public void tick(World world, Player player) {
        despawn(world, player);
        if (++cooldown < 20) {
            return;
        }
        cooldown = 0;

        if (world.dimension == Dimension.NETHER) {
            tickNether(world, player);
            return;
        }

        int hostiles = 0;
        int passives = 0;
        for (Mob mob : world.mobs()) {
            if (mob.hostile()) hostiles++;
            else passives++;
        }

        float daylight = world.daylight();
        if (daylight < NIGHT_THRESHOLD && hostiles < HOSTILE_CAP) {
            for (int i = 0; i < 6 && hostiles < HOSTILE_CAP; i++) {
                if (trySpawn(world, player, true)) {
                    hostiles++;
                }
            }
        }
        if (daylight > 0.5f && passives < PASSIVE_CAP) {
            for (int i = 0; i < 2 && passives < PASSIVE_CAP; i++) {
                if (trySpawn(world, player, false)) {
                    passives++;
                }
            }
        }
    }

    /** Nether spawning: zombie pigmen on the netherrack floor, light-agnostic. */
    private void tickNether(World world, Player player) {
        int count = world.mobs().size();
        for (int i = 0; i < 4 && count < HOSTILE_CAP; i++) {
            if (trySpawnNether(world, player)) {
                count++;
            }
        }
    }

    private boolean trySpawnNether(World world, Player player) {
        double angle = random.nextDouble() * Math.PI * 2;
        double dist = MIN_SPAWN_DISTANCE + random.nextDouble() * (MAX_SPAWN_DISTANCE - MIN_SPAWN_DISTANCE);
        int x = MathUtil.floor(player.x + Math.sin(angle) * dist);
        int z = MathUtil.floor(player.z + Math.cos(angle) * dist);
        if (world.getChunk(x >> 4, z >> 4) == null) {
            return false;
        }
        // topSolidY would find the bedrock roof; scan down for a cavern floor
        // (netherrack or soul sand) with two air blocks of headroom above it.
        int ground = -1;
        for (int y = NETHER_FLOOR_LIMIT; y >= 5; y--) {
            int id = world.getBlockId(x, y, z);
            if ((id == BlockRegistry.NETHERRACK || id == BlockRegistry.SOUL_SAND)
                    && world.getBlockId(x, y + 1, z) == BlockRegistry.AIR
                    && world.getBlockId(x, y + 2, z) == BlockRegistry.AIR) {
                ground = y;
                break;
            }
        }
        if (ground < 1) {
            return false;
        }
        world.spawnMob(new ZombiePigman(world, x + 0.5, ground + 1, z + 0.5));
        return true;
    }

    /** Pigmen spawn on the floor, never up against the bedrock roof. */
    private static final int NETHER_FLOOR_LIMIT = 118;

    private void despawn(World world, Player player) {
        for (Mob mob : world.mobs()) {
            double dx = mob.x - player.x;
            double dz = mob.z - player.z;
            boolean unloaded = world.getChunk(MathUtil.floor(mob.x) >> 4, MathUtil.floor(mob.z) >> 4) == null;
            boolean tooFar = dx * dx + dz * dz > DESPAWN_DISTANCE * DESPAWN_DISTANCE;
            if (unloaded || (tooFar && !mob.persistent())) {
                mob.removed = true;
            }
        }
        world.mobs().removeIf(m -> m.removed);
    }

    private boolean trySpawn(World world, Player player, boolean hostile) {
        double angle = random.nextDouble() * Math.PI * 2;
        double dist = MIN_SPAWN_DISTANCE + random.nextDouble() * (MAX_SPAWN_DISTANCE - MIN_SPAWN_DISTANCE);
        int x = MathUtil.floor(player.x + Math.sin(angle) * dist);
        int z = MathUtil.floor(player.z + Math.cos(angle) * dist);
        if (world.getChunk(x >> 4, z >> 4) == null) {
            return false;
        }

        int ground = world.topSolidY(x, z);
        if (ground < 1 || ground > 250) {
            return false;
        }
        Block floor = world.getBlock(x, ground, z);
        if (floor.liquid || !floor.solid) {
            return false;
        }
        if (world.getBlockId(x, ground + 1, z) != BlockRegistry.AIR
                || world.getBlockId(x, ground + 2, z) != BlockRegistry.AIR) {
            return false;
        }
        if (!hostile && floor.id != BlockRegistry.GRASS) {
            return false;
        }

        double mx = x + 0.5;
        double my = ground + 1;
        double mz = z + 0.5;
        Mob mob;
        if (hostile) {
            int roll = random.nextInt(20);
            if (roll < 6) {
                mob = new Zombie(world, mx, my, mz);
            } else if (roll < 11) {
                mob = new Skeleton(world, mx, my, mz);
            } else if (roll < 15) {
                mob = new Creeper(world, mx, my, mz);
            } else if (roll < 18) {
                mob = new Spider(world, mx, my, mz);
            } else {
                mob = new Slime(world, 2, mx, my, mz);
            }
        } else {
            int roll = random.nextInt(10);
            if (roll < 4) {
                mob = new Pig(world, mx, my, mz);
            } else if (roll < 7) {
                mob = new Sheep(world, mx, my, mz);
            } else if (roll < 9) {
                mob = new Cow(world, mx, my, mz);
            } else {
                mob = new Chicken(world, mx, my, mz);
            }
        }
        world.spawnMob(mob);
        return true;
    }
}
