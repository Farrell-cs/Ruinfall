package com.Ruinfall.frontend.systems;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Singleton + Observer pattern implementation.
 * Central event bus for game-wide events such as item pickups,
 * stalactite falls, pogo bounces, and more.
 */
public class GameEventBus {

    // ------------------------------------------------------------------ //
    //  Singleton
    // ------------------------------------------------------------------ //

    private static volatile GameEventBus instance;

    private GameEventBus() {}

    public static GameEventBus getInstance() {
        GameEventBus current = instance;
        if (current == null) {
            synchronized (GameEventBus.class) {
                current = instance;
                if (current == null) {
                    current = new GameEventBus();
                    instance = current;
                }
            }
        }
        return current;
    }

    // ------------------------------------------------------------------ //
    //  Events
    // ------------------------------------------------------------------ //

    public enum GameEvent {
        ITEM_COLLECTED,
        POGO_BOUNCE,
        STALACTITE_TRIGGERED,
        STALACTITE_LANDED,
        CRYSTAL_SHATTERED,
        ROCK_SHATTERED,
        ROCK_BROKEN,
        BARREL_HIT,
        BARREL_EXPLODED,
        BARREL_RESPAWNED,
        BOMB_DROPPED,
        PLAYER_BOMB_EXPLODED,
        PLAYER_HIT_SPIKES,
        PLAYER_HIT_LAVA,
        SWING_EXECUTED,
        PLAYER_DASH_START,
        PLAYER_DASH_END,
        PLAYER_SHIELD_BROKEN,
        PLAYER_SHOCKWAVE_ULTIMATE,
        GRAPPLE_LATCHED,
        BOSS_SHOCKWAVE,
        BOSS_PARRIED,
        BOSS_DAZED,
        BOSS_TUNNEL_BREACH,
        BOSS_WALL_BREACH,
        BOSS_FLOOR_BREACH,
        BOSS_MOUTH_GRAB,
        BOSS_TRANSITION_BEGIN,
        BOSS_TRANSITION_COMPLETE,
        BOSS_LAYOUT_SWAP,
        BOSS_VOLCANIC_AWAKENING,
        BOSS_STAGE_CHANGED,
        BOSS_STAGE2_TELEGRAPH,
        BOSS_HIT,
        BOSS_DEATH_STARTED,
        BOSS_DEFEATED,
        BULLET_SPAWNED,
        BUBBLE_POPPED,
        HOMING_ORB_POPPED,
        BOSS_SHIELD_DEFLECT,
        BOSS_SHIELD_SHATTERED,
        SHIELD_PILLAR_HIT,
        SHIELD_PILLAR_SHATTERED,
        BOSS_BLINK_TELEGRAPH,
        BOSS_BLINK,
        BULLET_HIT,
        BULLET_SLICED,
        HUD_PLAYER_UPDATED,
        HUD_BOSS_UPDATED,
        HUD_TIMER_UPDATED
    }

    // ------------------------------------------------------------------ //
    //  Listener interface
    // ------------------------------------------------------------------ //

    public interface GameEventListener {
        /**
         * Called when the subscribed event fires.
         *
         * @param event   the event that occurred
         * @param payload optional context object (may be null)
         */
        void onEvent(GameEvent event, Object payload);
    }

    // ------------------------------------------------------------------ //
    //  Internal listener registry
    // ------------------------------------------------------------------ //

    private final Map<GameEvent, List<GameEventListener>> listeners =
            new EnumMap<>(GameEvent.class);

    @SuppressWarnings("unchecked")
    private final List<GameEventListener>[] dispatchScratch = new List[] {
            new ArrayList<>(16),
            new ArrayList<>(16),
            new ArrayList<>(16),
            new ArrayList<>(16)
    };
    private int dispatchDepth = 0;

    // ------------------------------------------------------------------ //
    //  Public API
    // ------------------------------------------------------------------ //

    /**
     * Subscribe a listener to a specific event.
     *
     * @param event    the event to listen for
     * @param listener the listener to register
     */
    public void subscribe(GameEvent event, GameEventListener listener) {
        if (event == null || listener == null) return;
        List<GameEventListener> list = listeners.computeIfAbsent(event, k -> new ArrayList<>());
        if (!list.contains(listener)) {
            list.add(listener);
        }
    }

    /**
     * Unsubscribe a listener from a specific event.
     *
     * @param event    the event to stop listening for
     * @param listener the listener to remove
     */
    public void unsubscribe(GameEvent event, GameEventListener listener) {
        List<GameEventListener> list = listeners.get(event);
        if (list != null) {
            list.remove(listener);
        }
    }

    /**
     * Publish an event to all registered listeners without per-frame allocations.
     *
     * @param event   the event to fire
     * @param payload optional context object (may be null)
     */
    public void publish(GameEvent event, Object payload) {
        List<GameEventListener> list = listeners.get(event);
        if (list == null || list.isEmpty()) {
            return;
        }
        int depth = dispatchDepth++;
        List<GameEventListener> snapshot = (depth < dispatchScratch.length)
                ? dispatchScratch[depth]
                : new ArrayList<>(list.size());
        snapshot.clear();
        snapshot.addAll(list);
        try {
            for (int i = 0; i < snapshot.size(); i++) {
                snapshot.get(i).onEvent(event, payload);
            }
        } finally {
            snapshot.clear();
            dispatchDepth--;
        }
    }

    /**
     * Convenience overload — publish with no payload.
     */
    public void publish(GameEvent event) {
        publish(event, null);
    }

    /**
     * Remove all listeners (useful for scene transitions / testing).
     */
    public void clearAll() {
        listeners.clear();
    }
}
