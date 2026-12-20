package ru.hugmod;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;

/** Мелкие помощники для частиц и звуков (учитывают настройки конфига). */
final class HugFx {
    private HugFx() {}

    static void particle(ServerWorld w, ParticleEffect type, double x, double y, double z,
                         int count, double dx, double dy, double dz, double speed) {
        if (!HugMod.config().particles) return;
        w.spawnParticles(type, x, y, z, count, dx, dy, dz, speed);
    }

    /** Частица с заданной скоростью (count = 0 -> смещение трактуется как скорость). */
    static void moving(ServerWorld w, ParticleEffect type, double x, double y, double z,
                       double vx, double vy, double vz) {
        if (!HugMod.config().particles) return;
        w.spawnParticles(type, x, y, z, 0, vx, vy, vz, 1.0);
    }

    /** Расходящееся кольцо частиц. */
    static void ring(ServerWorld w, ParticleEffect type, Vec3d c, double radius, int points,
                     double outward, double up) {
        if (!HugMod.config().particles) return;
        for (int i = 0; i < points; i++) {
            double a = (Math.PI * 2.0) * i / points;
            double cx = Math.cos(a), cz = Math.sin(a);
            w.spawnParticles(type, c.x + cx * radius, c.y, c.z + cz * radius,
                    0, cx * outward, up, cz * outward, 1.0);
        }
    }

    static void sound(ServerWorld w, double x, double y, double z, SoundEvent s, float volume, float pitch) {
        if (!HugMod.config().sounds) return;
        w.playSound(null, x, y, z, s, SoundCategory.PLAYERS, volume, pitch);
    }
}
