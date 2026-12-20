package ru.hugmod.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.util.math.MathHelper;

/**
 * Математика позы объятия. Фазы (доля от общей длительности):
 *  0.00-0.15  руки разводятся вперёд (приглашение)
 *  0.12-0.32  руки смыкаются вокруг партнёра
 *  0.32-0.78  удержание, лёгкое "сжатие" и наклон головы
 *  0.78-0.90  руки размыкаются
 *  0.90-1.00  руки опускаются
 */
public final class HugPose {
    private HugPose() {}

    public static void apply(ModelPart head, ModelPart rightArm, ModelPart leftArm, float elapsed, int total) {
        float p = MathHelper.clamp(elapsed / Math.max(1, total), 0f, 1f);

        float reach = smooth(p, 0.00f, 0.15f);
        float wrap = smooth(p, 0.12f, 0.32f) * (1f - smooth(p, 0.78f, 0.90f));
        float k = reach * (1f - smooth(p, 0.90f, 1.00f));

        float squeeze = MathHelper.sin(elapsed * 0.55f) * 0.05f * wrap;

        // Отрицательный yaw правой руки = наружу, положительный = внутрь (к партнёру).
        float yaw = MathHelper.lerp(wrap, -0.55f, 0.85f) + squeeze;
        float pitch = -1.45f * k;

        rightArm.pitch = pitch;
        leftArm.pitch = pitch;
        rightArm.yaw = yaw * k;
        leftArm.yaw = -yaw * k;
        rightArm.roll = 0f;
        leftArm.roll = 0f;

        head.pitch += 0.10f * wrap;
        head.roll = 0.20f * wrap;
    }

    private static float smooth(float x, float e0, float e1) {
        float t = MathHelper.clamp((x - e0) / (e1 - e0), 0f, 1f);
        return t * t * (3f - 2f * t);
    }
}
