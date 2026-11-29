package dev.blippus;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Client-side memory of which players are hosting and how far along. Plain data, safe on any side. */
public final class BellyState {
    private static final Map<UUID, Integer> PROGRESS = new ConcurrentHashMap<>();

    private BellyState() {}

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
    }
}
