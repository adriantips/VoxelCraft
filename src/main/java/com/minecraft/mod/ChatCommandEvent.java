package com.minecraft.mod;

import com.minecraft.entity.Player;

/**
 * Fired when the player enters a slash command. The mod may consume it by
 * calling {@link #setHandled} (which also cancels the default parsing), reply
 * via {@link #reply}, or leave it for the game. {@code name} is the command word
 * without its leading slash; {@code args} are the remaining tokens.
 */
public final class ChatCommandEvent extends ModEvent {

    public final WorldAccessor world;
    public final Player player;
    public final String name;
    public final String[] args;

    private boolean handled;
    private final StringBuilder replies = new StringBuilder();

    public ChatCommandEvent(WorldAccessor world, Player player, String name, String[] args) {
        this.world = world;
        this.player = player;
        this.name = name;
        this.args = args;
    }

    public boolean isHandled() {
        return handled;
    }

    /** Marks the command consumed; the game will not parse it further. */
    public void setHandled(boolean handled) {
        this.handled = handled;
        setCancelled(handled);
    }

    /** Queues a chat line to show the player. */
    public void reply(String message) {
        if (replies.length() > 0) {
            replies.append('\n');
        }
        replies.append(message);
        setHandled(true);
    }

    /** Accumulated reply text, or empty if the mod said nothing. */
    public String replyText() {
        return replies.toString();
    }

    @Override
    public EventType type() {
        return EventType.CHAT_COMMAND;
    }

    @Override
    public boolean isCancellable() {
        return true;
    }
}
