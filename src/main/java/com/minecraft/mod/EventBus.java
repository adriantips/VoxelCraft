package com.minecraft.mod;

import java.util.function.Consumer;

/**
 * Per-mod event subscription surface. Handlers registered here are invoked when
 * the game posts a matching {@link ModEvent}. Subscriptions are torn down
 * automatically when the mod unloads.
 */
public interface EventBus {

    /**
     * Subscribes {@code handler} to events of {@code type}. The handler's
     * parameter must match the event class paired with the type (e.g.
     * {@link BlockBreakEvent} for {@link EventType#BLOCK_BREAK}).
     */
    <E extends ModEvent> void on(EventType type, Consumer<E> handler);
}
