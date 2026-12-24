package dev.blippus;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Client-side memory of which players are hosting and how far along. Plain data, safe on any side. */
public final class BellyState {
    private static final Map<UUID, Integer> PROGRESS = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> KICKS = new ConcurrentHashMap<>();
    private static volatile boolean labor;

    private BellyState() {}

    public static void setLabor(boolean value) {
        labor = value;
    }

    public static boolean isLabor() {
        return labor;
    }

    /** Remembers (in wall-clock time) when this player's Blip last kicked. */
    public static void kick(UUID player) {
        KICKS.put(player, System.currentTimeMillis());
    }

    /** Ticks (1/20 s) since the last kick, or a huge number if none. */
    public static float kickAge(UUID player) {
        Long t = KICKS.get(player);
        return t == null ? 9999.0F : (System.currentTimeMillis() - t) / 50.0F;
    }

    public static void set(UUID player, int percent) {
        if (percent < 0) {
            PROGRESS.remove(player);
        } else {
            PROGRESS.put(player, Math.min(100, percent));
        }
    }

    /** 0 to 100, or -1 if this player is not hosting. */
    public static int get(UUID player) {
        return PROGRESS.getOrDefault(player, -1);
    }

    public static void clear() {
        PROGRESS.clear();
        KICKS.clear();
        labor = false;
    }
}
