package com.vanillafight;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Which animation each player is playing (client side). */
public final class Anims {
    public record Playing(int id, long start) {
        public float seconds() { return (System.currentTimeMillis() - start) / 1000f; }
    }
    private static final Map<Integer, Playing> ALL = new ConcurrentHashMap<>();

    public static void play(int entity, int id) {
        if (id == 0) ALL.remove(entity);
        else ALL.put(entity, new Playing(id, System.currentTimeMillis()));
    }

    public static Playing get(int entity) {
        Playing p = ALL.get(entity);
        if (p == null) return null;
        float length = switch (p.id) {
            case 6 -> 1.2f;
            case 8, 9 -> 0.8f;
            case 10 -> 2.0f;
            case 12 -> 3600f;
            default -> p.id >= 20 ? 30f : 0.4f;
        };
        if (p.seconds() > length) { ALL.remove(entity); return null; }
        return p;
    }

    public static void clear() { ALL.clear(); }
}
