package com.minecraft.mod;

import java.util.function.Consumer;

/**
 * Per-mod event bus. Subscriptions are tagged with the mod's key so unloading
 * the mod removes them all in one call.
 */
final class EventBusImpl implements EventBus {

    private final Object modKey;

    EventBusImpl(Object modKey) {
        this.modKey = modKey;
    }

    @Override
    public <E extends ModEvent> void on(EventType type, Consumer<E> handler) {
        ModEvents.subscribe(modKey, type, handler);
    }
}
