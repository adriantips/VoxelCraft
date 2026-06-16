package com.minecraft.mod;

/**
 * Default {@link ModContext}. One instance per loaded mod: its logger carries
 * the mod id and its event bus is keyed to the mod so a reload tears down only
 * that mod's handlers. The world is resolved live from {@link ModEvents} so it
 * is null during {@code onLoad} and valid during gameplay events.
 */
public final class ModContextImpl implements ModContext {

    private final BlockRegistry blocks;
    private final ItemRegistry items;
    private final RecipeRegistry recipes;
    private final EntityRegistry entities;
    private final EventBus events;
    private final Logger logger;

    public ModContextImpl(String modId, Object modKey) {
        this.logger = new ConsoleLogger(modId);
        this.blocks = new ModBlockRegistryImpl(logger);
        this.items = new ModItemRegistryImpl(logger);
        this.recipes = new ModRecipeRegistryImpl(logger);
        this.entities = new ModEntityRegistryImpl(logger);
        this.events = new EventBusImpl(modKey);
    }

    @Override
    public BlockRegistry blocks() {
        return blocks;
    }

    @Override
    public ItemRegistry items() {
        return items;
    }

    @Override
    public RecipeRegistry recipes() {
        return recipes;
    }

    @Override
    public EntityRegistry entities() {
        return entities;
    }

    @Override
    public EventBus events() {
        return events;
    }

    @Override
    public WorldAccessor world() {
        return ModEvents.world();
    }

    @Override
    public Logger logger() {
        return logger;
    }
}
