package com.minecraft.mod;

/**
 * The gateway a mod uses to reach every game system. A fresh context is created
 * per loaded mod so a mod's logger carries its id and its registrations can be
 * attributed back to it.
 */
public interface ModContext {

    BlockRegistry blocks();

    ItemRegistry items();

    RecipeRegistry recipes();

    EntityRegistry entities();

    EventBus events();

    /** The live world, or null during {@link ModEntry#onLoad}. */
    WorldAccessor world();

    /** Logger routed to System.out and the mod creator console. */
    Logger logger();
}
