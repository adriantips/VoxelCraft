package com.minecraft.mod;

/**
 * The gameplay hooks a mod can subscribe to via {@link EventBus#on}. Each
 * constant pairs with a specific event class delivered to the handler.
 */
public enum EventType {
    /** {@link BlockBreakEvent} — fired before a block is removed; cancellable. */
    BLOCK_BREAK,
    /** {@link PlayerTickEvent} — fired every simulation tick for the player. */
    PLAYER_TICK,
    /** {@link ItemUseEvent} — fired when the player right-clicks with an item; cancellable. */
    ITEM_USE,
    /** {@link MobDeathEvent} — fired when a mob dies. */
    MOB_DEATH,
    /** {@link ChatCommandEvent} — fired for a slash command; cancellable + handle. */
    CHAT_COMMAND,
    /** {@link WorldLoadEvent} — fired once a world becomes available. */
    WORLD_LOAD,
    /** {@link ChunkPopulateEvent} — fired after a chunk's terrain is generated. */
    CHUNK_POPULATE
}
