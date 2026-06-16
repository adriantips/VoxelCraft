package com.minecraft.mod;

import com.minecraft.entity.Mob;
import com.minecraft.entity.Player;
import com.minecraft.world.World;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Central event dispatcher bridging the game and every loaded mod. Mods
 * subscribe through their per-mod {@link EventBus}; the game posts events at
 * gameplay seams via the typed {@code post*} helpers. Subscriptions are keyed by
 * mod so a single unload tears down all of that mod's handlers.
 *
 * <p>All methods are static and synchronized: handler registration happens on
 * the load thread while posting happens on the game thread.
 */
public final class ModEvents {

    private record Sub(Object modKey, Consumer<ModEvent> handler) {
    }

    private static final Map<EventType, List<Sub>> HANDLERS = new EnumMap<>(EventType.class);
    private static volatile WorldAccessor world;
    private static World boundWorld;

    private ModEvents() {
    }

    /** Subscribes a handler under a mod key; returns it through the typed bus. */
    @SuppressWarnings("unchecked")
    static synchronized <E extends ModEvent> void subscribe(Object modKey, EventType type,
                                                            Consumer<E> handler) {
        HANDLERS.computeIfAbsent(type, t -> new ArrayList<>())
                .add(new Sub(modKey, (Consumer<ModEvent>) handler));
    }

    /** Removes every handler registered under {@code modKey} (mod unload). */
    static synchronized void unsubscribeAll(Object modKey) {
        for (List<Sub> list : HANDLERS.values()) {
            list.removeIf(s -> s.modKey() == modKey);
        }
    }

    /** Drops all handlers (full reset, e.g. returning to the title screen). */
    public static synchronized void clear() {
        HANDLERS.clear();
        world = null;
    }

    /** True if any mod listens for this event (lets the game skip work). */
    public static synchronized boolean hasHandlers(EventType type) {
        List<Sub> list = HANDLERS.get(type);
        return list != null && !list.isEmpty();
    }

    /** Dispatches an event to every subscribed handler, isolating failures. */
    public static synchronized void post(ModEvent event) {
        List<Sub> list = HANDLERS.get(event.type());
        if (list == null || list.isEmpty()) {
            return;
        }
        for (Sub sub : List.copyOf(list)) {
            try {
                sub.handler().accept(event);
            } catch (Throwable t) {
                System.err.println("[MOD] event handler for " + event.type() + " failed: " + t);
            }
        }
    }

    // ---- World binding -------------------------------------------------------

    public static void setWorld(WorldAccessor accessor) {
        world = accessor;
    }

    public static WorldAccessor world() {
        return world;
    }

    /**
     * Binds the active world for gameplay events. Cheap to call every tick: it
     * only rebuilds the accessor and posts {@link WorldLoadEvent} when the world
     * actually changes. Passing null unbinds (e.g. back to the title screen).
     */
    public static synchronized void bindWorld(World w) {
        if (w == boundWorld) {
            return;
        }
        boundWorld = w;
        if (w == null) {
            world = null;
            return;
        }
        world = new WorldAccessorImpl(w);
        post(new WorldLoadEvent(world));
    }

    // ---- Typed game-side posters --------------------------------------------

    /** @return true if a mod cancelled the break (block should stay). */
    public static boolean postBlockBreak(Player player, int x, int y, int z, int blockId) {
        if (!hasHandlers(EventType.BLOCK_BREAK)) {
            return false;
        }
        BlockBreakEvent e = new BlockBreakEvent(world, player, x, y, z, blockId);
        post(e);
        return e.isCancelled();
    }

    public static void postPlayerTick(Player player) {
        if (hasHandlers(EventType.PLAYER_TICK)) {
            post(new PlayerTickEvent(world, player));
        }
    }

    /** @return true if a mod cancelled the use. */
    public static boolean postItemUse(Player player, int itemId, int x, int y, int z) {
        if (!hasHandlers(EventType.ITEM_USE)) {
            return false;
        }
        ItemUseEvent e = new ItemUseEvent(world, player, itemId, x, y, z);
        post(e);
        return e.isCancelled();
    }

    public static void postMobDeath(Mob mob) {
        if (hasHandlers(EventType.MOB_DEATH)) {
            post(new MobDeathEvent(world, mob));
        }
    }

    public static void postWorldLoad(World w) {
        post(new WorldLoadEvent(world));
    }

    public static void postChunkPopulate(int chunkX, int chunkZ) {
        if (hasHandlers(EventType.CHUNK_POPULATE)) {
            post(new ChunkPopulateEvent(world, chunkX, chunkZ));
        }
    }

    /**
     * Posts a chat command. Returns the event so the caller can read
     * {@link ChatCommandEvent#isHandled} and {@link ChatCommandEvent#replyText}.
     */
    public static ChatCommandEvent postChatCommand(Player player, String name, String[] args) {
        ChatCommandEvent e = new ChatCommandEvent(world, player, name, args);
        if (hasHandlers(EventType.CHAT_COMMAND)) {
            post(e);
        }
        return e;
    }
}
