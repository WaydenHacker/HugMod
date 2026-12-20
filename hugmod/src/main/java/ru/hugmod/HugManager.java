package ru.hugmod;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Хранит активные объятия, кулдауны и реагирует на триггеры (Shift, ПКМ, команда). */
public final class HugManager {
    final MinecraftServer server;
    final Map<UUID, HugSession> sessions = new HashMap<>();
    final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Set<UUID> wasSneaking = new HashSet<>();
    private int tickCounter;

    HugManager(MinecraftServer server) {
        this.server = server;
    }

    // ------------------------------------------------------------------ тик

    public void tick() {
        tickCounter++;
        HugConfig cfg = HugMod.config();

        if (!sessions.isEmpty()) {
            for (HugSession s : new HashSet<>(sessions.values())) {
                s.tick();
            }
        }

        for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
            UUID id = p.getUuid();
            boolean sneaking = p.isSneaking();
            boolean was = wasSneaking.contains(id);

            if (sneaking && !was) {
                wasSneaking.add(id);
                if (cfg.sneakTrigger) onSneak(p);
            } else if (!sneaking && was) {
                wasSneaking.remove(id);
            }
        }

        if (cfg.autoHint && cfg.sneakTrigger && tickCounter % 10 == 0) {
            showHints();
        }
    }

    private void onSneak(ServerPlayerEntity p) {
        if (!canStart(p)) return;
        ServerPlayerEntity target = findNearby(p, HugMod.config().triggerRange);
        if (target != null) tryHug(p, target, HugMod.config().triggerRange);
    }

    private void showHints() {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isSneaking() || !canStart(p)) continue;
            ServerPlayerEntity target = findNearby(p, HugMod.config().triggerRange);
            if (target != null) {
                p.sendMessage(ColorText.parse(
                        HugMod.config().msg("hint").replace("%player%", target.getName().getString())), true);
            }
        }
    }

    // ------------------------------------------------------------------ проверки

    boolean onCooldown(ServerPlayerEntity p) {
        Long last = cooldowns.get(p.getUuid());
        if (last == null) return false;
        return System.currentTimeMillis() - last < HugMod.config().cooldownSeconds * 1000L;
    }

    boolean canStart(ServerPlayerEntity p) {
        return !sessions.containsKey(p.getUuid())
                && !onCooldown(p)
                && baseOk(p);
    }

    boolean canBeHugged(ServerPlayerEntity p) {
        return !HugMod.data().isDisabled(p.getUuid())
                && !sessions.containsKey(p.getUuid())
                && baseOk(p);
    }

    private boolean baseOk(ServerPlayerEntity p) {
        return !p.hasVehicle() && p.isAlive() && !p.isSpectator() && !p.isFallFlying() && !p.isSleeping();
    }

    /** Ближайший игрок, на которого смотрит p. */
    ServerPlayerEntity findNearby(ServerPlayerEntity p, double range) {
        double yaw = Math.toRadians(p.getYaw());
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);

        ServerPlayerEntity best = null;
        double bestDist = Double.MAX_VALUE;

        for (ServerPlayerEntity o : server.getPlayerManager().getPlayerList()) {
            if (o == p || o.getWorld() != p.getWorld() || !canBeHugged(o)) continue;
            if (Math.abs(o.getY() - p.getY()) > 1.5) continue;

            double dx = o.getX() - p.getX();
            double dz = o.getZ() - p.getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > range) continue;
            if (d > 0.3 && (dx * fx + dz * fz) / d < 0.5) continue;

            if (d < bestDist) {
                bestDist = d;
                best = o;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ запуск

    public void tryHug(ServerPlayerEntity a, ServerPlayerEntity b, double range) {
        String bName = b.getName().getString();

        if (a == b) {
            send(a, "self", "");
            return;
        }
        if (sessions.containsKey(a.getUuid())) {
            send(a, "busy", a.getName().getString());
            return;
        }
        if (onCooldown(a)) {
            send(a, "cooldown", "");
            return;
        }
        if (!baseOk(a)) return;

        if (HugMod.data().isDisabled(b.getUuid())) {
            send(a, "disabled", bName);
            return;
        }
        if (sessions.containsKey(b.getUuid()) || !baseOk(b)) {
            send(a, "busy", bName);
            return;
        }
        if (a.getWorld() != b.getWorld() || a.squaredDistanceTo(b) > range * range) {
            send(a, "too-far", bName);
            return;
        }

        new HugSession(this, a, b).begin();
    }

    // ------------------------------------------------------------------ события

    public void onQuit(ServerPlayerEntity p) {
        wasSneaking.remove(p.getUuid());
        HugSession s = sessions.get(p.getUuid());
        if (s != null) s.end(false);
        cooldowns.remove(p.getUuid());
    }

    public void onDamage(ServerPlayerEntity p, float amount) {
        if (amount <= 0f || !HugMod.config().interruptOnDamage) return;
        HugSession s = sessions.get(p.getUuid());
        if (s != null) s.end(false);
    }

    public void endAll() {
        List<HugSession> list = new ArrayList<>(new HashSet<>(sessions.values()));
        for (HugSession s : list) s.end(false);
        sessions.clear();
    }

    // ------------------------------------------------------------------ сообщения

    void send(ServerPlayerEntity p, String key, String playerName) {
        p.sendMessage(ColorText.parse(HugMod.config().msg(key).replace("%player%", playerName)), false);
    }
}
