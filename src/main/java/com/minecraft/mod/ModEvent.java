package com.minecraft.mod;

/**
 * Base class for all mod events. Cancellable events stop the default game
 * behaviour when {@link #setCancelled(boolean) cancelled}; non-cancellable
 * events ignore the flag.
 */
public abstract class ModEvent {

    private boolean cancelled;

    public abstract EventType type();

    /** Whether this event kind can be cancelled. */
    public boolean isCancellable() {
        return false;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        if (isCancellable()) {
            this.cancelled = cancelled;
        }
    }
}
