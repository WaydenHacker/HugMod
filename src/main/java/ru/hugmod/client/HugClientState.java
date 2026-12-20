package ru.hugmod.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Какие игроки сейчас обнимаются (по данным от сервера). */
public final class HugClientState {
    private HugClientState() {}

    public static final class Pose {
        public final UUID partner;
        public final int total;
        public final int startTick;
        /** Время анимации модели в момент первого кадра (NaN = ещё не отрисован). */
        public float startAnim = Float.NaN;

        Pose(UUID partner, int total, int startTick) {
            this.partner = partner;
            this.total = total;
            this.startTick = startTick;
        }
    }

    private static final Map<UUID, Pose> POSES = new HashMap<>();
    private static int clientTicks;

    public static int ticks() {
        return clientTicks;
    }

    public static void start(UUID a, UUID b, int total) {
        POSES.put(a, new Pose(b, total, clientTicks));
        POSES.put(b, new Pose(a, total, clientTicks));
    }

    public static void stop(UUID a, UUID b) {
        POSES.remove(a);
        POSES.remove(b);
    }

    public static Pose get(UUID id) {
        return POSES.isEmpty() ? null : POSES.get(id);
    }

    public static void clear() {
        POSES.clear();
    }

    public static void tick() {
        clientTicks++;
        if (POSES.isEmpty()) return;
        // Страховка: если пакет окончания потерялся, убираем позу сами.
        Iterator<Map.Entry<UUID, Pose>> it = POSES.entrySet().iterator();
        while (it.hasNext()) {
            Pose p = it.next().getValue();
            if (clientTicks - p.startTick > p.total + 40) it.remove();
        }
    }
}
