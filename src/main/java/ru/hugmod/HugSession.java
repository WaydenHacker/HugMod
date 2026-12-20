package ru.hugmod;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import ru.hugmod.net.HugStatePayload;

import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Set;

/** Одно объятие между двумя игроками. Живёт total тиков. */
public final class HugSession {
    private static final Identifier LOCK_SPEED = Identifier.of(HugMod.MOD_ID, "hug_lock_speed");
    private static final Identifier LOCK_JUMP = Identifier.of(HugMod.MOD_ID, "hug_lock_jump");

    private final HugManager mgr;
    final ServerPlayerEntity a;
    final ServerPlayerEntity b;
    private final ServerWorld world;
    private final int total;

    private int t;
    private boolean done;
    private Vec3d center = Vec3d.ZERO;
    private Vec3d posA = Vec3d.ZERO;
    private Vec3d posB = Vec3d.ZERO;

    HugSession(HugManager mgr, ServerPlayerEntity a, ServerPlayerEntity b) {
        this.mgr = mgr;
        this.a = a;
        this.b = b;
        this.world = (ServerWorld) a.getWorld();
        this.total = Math.max(20, HugMod.config().durationTicks);
    }

    // ------------------------------------------------------------------ старт

    void begin() {
        long now = System.currentTimeMillis();
        mgr.cooldowns.put(a.getUuid(), now);
        mgr.cooldowns.put(b.getUuid(), now);
        mgr.sessions.put(a.getUuid(), this);
        mgr.sessions.put(b.getUuid(), this);

        // Геометрия: ставим игроков лицом друг к другу по обе стороны от центра.
        double dx = b.getX() - a.getX();
        double dz = b.getZ() - a.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.01) {
            double yaw = Math.toRadians(a.getYaw());
            dx = -Math.sin(yaw);
            dz = Math.cos(yaw);
            len = 1.0;
        }
        double nx = dx / len;
        double nz = dz / len;
        double cx = (a.getX() + b.getX()) / 2.0;
        double cz = (a.getZ() + b.getZ()) / 2.0;

        posA = fit(a, new Vec3d(cx - nx * 0.4, a.getY(), cz - nz * 0.4));
        posB = fit(b, new Vec3d(cx + nx * 0.4, b.getY(), cz + nz * 0.4));
        center = new Vec3d((posA.x + posB.x) / 2.0, Math.min(posA.y, posB.y), (posA.z + posB.z) / 2.0);

        a.networkHandler.requestTeleport(posA.x, posA.y, posA.z, yawOf(nx, nz), 8.0f);
        b.networkHandler.requestTeleport(posB.x, posB.y, posB.z, yawOf(-nx, -nz), 8.0f);

        lock(a);
        lock(b);

        sendState(true);

        HugFx.sound(world, center.x, center.y + 1, center.z, SoundEvents.BLOCK_WOOL_PLACE, 1.0f, 1.0f);
        HugFx.sound(world, center.x, center.y + 1, center.z, SoundEvents.ENTITY_VILLAGER_CELEBRATE, 0.6f, 1.3f);
        HugFx.ring(world, ParticleTypes.HAPPY_VILLAGER, center.add(0, 0.15, 0), 0.5, 12, 0.04, 0.02);
    }

    // ------------------------------------------------------------------ тик

    void tick() {
        if (done) return;
        if (!valid()) {
            end(false);
            return;
        }
        t++;

        if (HugMod.config().lockMovement) {
            hold(a, posA);
            hold(b, posB);
        }

        double cx = center.x;
        double cz = center.z;
        double by = center.y;
        double p = (double) t / total;

        // Двойная спираль из сердечек, поднимающаяся вокруг пары
        if (t % 2 == 0) {
            double ang = t * 0.42;
            double rise = ((t * 0.045) % 1.0) * 1.7;
            for (int k = 0; k < 2; k++) {
                double an = ang + k * Math.PI;
                HugFx.particle(world, ParticleTypes.HEART,
                        cx + Math.cos(an) * 0.8, by + 0.2 + rise, cz + Math.sin(an) * 0.8,
                        1, 0, 0, 0, 0);
            }
        }

        // Искры радости на уровне груди
        if (t % 5 == 0) {
            HugFx.particle(world, ParticleTypes.HAPPY_VILLAGER, cx, by + 1.1, cz, 4, 0.45, 0.35, 0.45, 0.0);
        }

        // Лепестки сакуры над головами
        if (t % 4 == 0) {
            HugFx.particle(world, ParticleTypes.CHERRY_LEAVES, cx, by + 2.3, cz, 2, 0.5, 0.15, 0.5, 0.0);
        }

        // Пульсирующее кольцо на земле раз в полсекунды
        if (t % 10 == 0) {
            HugFx.ring(world, ParticleTypes.END_ROD, center.add(0, 0.12, 0), 0.7, 14, 0.05, 0.015);
        }

        // Звуки: мурчание раз в секунду + колокольчик в момент, когда руки сомкнулись
        if (t % 20 == 10) {
            HugFx.sound(world, cx, by + 1, cz, SoundEvents.ENTITY_CAT_PURR, 0.8f, 1.2f);
        }
        if (t == (int) (total * 0.3)) {
            HugFx.sound(world, cx, by + 1, cz, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.4f);
            swing(a, Hand.MAIN_HAND);
            swing(b, Hand.MAIN_HAND);
        }

        // Лёгкие замахи руками для игроков без клиентского мода
        if (t == 2) {
            swing(a, Hand.MAIN_HAND);
            swing(b, Hand.OFF_HAND);
        } else if (t % 12 == 6 && p > 0.3 && p < 0.85) {
            swing(a, Hand.OFF_HAND);
            swing(b, Hand.MAIN_HAND);
        }

        // Весёлый подскок перед финалом
        if (HugMod.config().hopAtEnd && t == total - 8) {
            hop(a, 0.28);
            hop(b, 0.28);
        }

        if (t >= total) {
            end(true);
        }
    }

    // ------------------------------------------------------------------ конец

    void end(boolean success) {
        if (done) return;
        done = true;

        mgr.sessions.remove(a.getUuid(), this);
        mgr.sessions.remove(b.getUuid(), this);

        unlock(a);
        unlock(b);
        sendState(false);

        if (success) {
            double cx = center.x;
            double cz = center.z;
            double y = center.y + 1.2;

            // Финальный салют
            HugFx.particle(world, ParticleTypes.HEART, cx, y, cz, 28, 0.6, 0.5, 0.6, 0.25);
            HugFx.particle(world, ParticleTypes.NOTE, cx, y + 0.7, cz, 8, 0.5, 0.3, 0.5, 1.0);
            HugFx.particle(world, ParticleTypes.FIREWORK, cx, y, cz, 14, 0.4, 0.4, 0.4, 0.12);
            HugFx.particle(world, ParticleTypes.HAPPY_VILLAGER, cx, y, cz, 16, 0.6, 0.5, 0.6, 0.0);
            HugFx.ring(world, ParticleTypes.END_ROD, center.add(0, 0.15, 0), 0.5, 20, 0.12, 0.03);
            HugFx.sound(world, cx, y, cz, SoundEvents.ENTITY_PLAYER_LEVELUP, 0.6f, 0.8f);
            HugFx.sound(world, cx, y, cz, SoundEvents.ENTITY_PLAYER_LEVELUP, 0.4f, 1.6f);
            HugFx.sound(world, cx, y, cz, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.5f);

            applyFinishEffects(a);
            applyFinishEffects(b);

            HugMod.data().recordHug(a.getUuid(), b.getUuid());

            mgr.send(a, "hugged-by-you", b.getName().getString());
            mgr.send(b, "hugged-you", a.getName().getString());
        } else {
            mgr.send(a, "interrupted", "");
            mgr.send(b, "interrupted", "");
        }
    }

    // ------------------------------------------------------------------ служебное

    private boolean valid() {
        return online(a) && online(b)
                && a.isAlive() && b.isAlive()
                && a.getWorld() == b.getWorld()
                && !a.hasVehicle() && !b.hasVehicle()
                && a.squaredDistanceTo(b) < 6.25;
    }

    private boolean online(ServerPlayerEntity p) {
        return !p.isRemoved() && mgr.server.getPlayerManager().getPlayer(p.getUuid()) == p;
    }

    /** Если свободно - берём желаемую точку, иначе остаёмся где стоим. */
    private Vec3d fit(ServerPlayerEntity p, Vec3d want) {
        Vec3d cur = p.getPos();
        Box moved = p.getBoundingBox().offset(want.x - cur.x, want.y - cur.y, want.z - cur.z);
        return p.getWorld().isSpaceEmpty(p, moved) ? want : cur;
    }

    private static float yawOf(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    /** Возвращает игрока на место, если его сдвинуло (толчок, вода и т.п.), не трогая взгляд. */
    private void hold(ServerPlayerEntity p, Vec3d pos) {
        double ddx = p.getX() - pos.x;
        double ddz = p.getZ() - pos.z;
        if (ddx * ddx + ddz * ddz > 0.2) {
            p.networkHandler.requestTeleport(pos.x, p.getY(), pos.z, 0.0f, 0.0f,
                    EnumSet.of(PositionFlag.X_ROT, PositionFlag.Y_ROT));
        }
    }

    private void swing(ServerPlayerEntity p, Hand hand) {
        p.swingHand(hand, true);
    }

    private void hop(ServerPlayerEntity p, double power) {
        p.setVelocity(0.0, power, 0.0);
        p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
    }

    private void lock(ServerPlayerEntity p) {
        if (!HugMod.config().lockMovement) return;
        addLock(p, EntityAttributes.GENERIC_MOVEMENT_SPEED, LOCK_SPEED);
        addLock(p, EntityAttributes.GENERIC_JUMP_STRENGTH, LOCK_JUMP);
    }

    private void unlock(ServerPlayerEntity p) {
        removeLock(p, EntityAttributes.GENERIC_MOVEMENT_SPEED, LOCK_SPEED);
        removeLock(p, EntityAttributes.GENERIC_JUMP_STRENGTH, LOCK_JUMP);
    }

    private static void addLock(ServerPlayerEntity p, RegistryEntry<EntityAttribute> attr, Identifier id) {
        EntityAttributeInstance inst = p.getAttributeInstance(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        inst.addTemporaryModifier(new EntityAttributeModifier(id, -1.0,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void removeLock(ServerPlayerEntity p, RegistryEntry<EntityAttribute> attr, Identifier id) {
        EntityAttributeInstance inst = p.getAttributeInstance(attr);
        if (inst != null) inst.removeModifier(id);
    }

    private void applyFinishEffects(ServerPlayerEntity p) {
        for (HugConfig.FinishEffect fe : HugMod.config().finishEffects) {
            Identifier id = Identifier.tryParse(fe.id);
            if (id == null || fe.seconds <= 0) continue;
            Registries.STATUS_EFFECT.getEntry(id).ifPresent(entry ->
                    p.addStatusEffect(new StatusEffectInstance(entry, fe.seconds * 20, Math.max(0, fe.amplifier),
                            false, true, true)));
        }
    }

    /** Отправляем состояние всем модифицированным клиентам, которые видят пару. */
    private void sendState(boolean start) {
        HugStatePayload payload = new HugStatePayload(a.getUuid(), b.getUuid(), total, start);
        Set<ServerPlayerEntity> audience = new LinkedHashSet<>();
        audience.add(a);
        audience.add(b);
        audience.addAll(PlayerLookup.tracking(a));
        audience.addAll(PlayerLookup.tracking(b));
        for (ServerPlayerEntity viewer : audience) {
            if (ServerPlayNetworking.canSend(viewer, HugStatePayload.ID)) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
    }
}
