package com.minecraft.mod;

import com.minecraft.item.ItemRegistry;
import com.minecraft.world.BlockRegistry;
import com.minecraft.world.Chunk;
import com.minecraft.world.WeatherState;
import com.minecraft.world.World;

/** Default {@link WorldAccessor} wrapping the game {@link World}. */
final class WorldAccessorImpl implements WorldAccessor {

    private final World world;

    WorldAccessorImpl(World world) {
        this.world = world;
    }

    @Override
    public int getBlock(int x, int y, int z) {
        return world.getBlockId(x, y, z);
    }

    @Override
    public void setBlock(int x, int y, int z, int id) {
        world.setBlock(x, y, z, id);
    }

    @Override
    public String blockName(int x, int y, int z) {
        return ItemRegistry.name(world.getBlockId(x, y, z));
    }

    @Override
    public int surfaceY(int x, int z) {
        for (int y = Chunk.HEIGHT - 1; y >= 0; y--) {
            int id = world.getBlockId(x, y, z);
            if (id != BlockRegistry.AIR && BlockRegistry.get(id).solid) {
                return y;
            }
        }
        return 0;
    }

    @Override
    public long timeOfDay() {
        return world.timeOfDay();
    }

    @Override
    public boolean isRaining() {
        return world.weatherState() != WeatherState.CLEAR;
    }

    @Override
    public World raw() {
        return world;
    }
}
