package ru.hugmod.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;

/** Мягкое розовое свечение по верхнему и нижнему краю экрана, пока тебя обнимают. */
public final class HugOverlay {
    private HugOverlay() {}

    public static void render(DrawContext ctx) {
        ClientConfig cfg = ClientConfig.get();
        if (!cfg.screenGlow || cfg.glowStrength <= 0f) return;

        ClientPlayerEntity me = MinecraftClient.getInstance().player;
        if (me == null) return;
        HugClientState.Pose pose = HugClientState.get(me.getUuid());
        if (pose == null) return;

        float p = MathHelper.clamp((HugClientState.ticks() - pose.startTick) / (float) Math.max(1, pose.total), 0f, 1f);
        float envelope = MathHelper.sin(p * (float) Math.PI);
        float pulse = 0.85f + 0.15f * MathHelper.sin(HugClientState.ticks() * 0.4f);
        int alpha = (int) MathHelper.clamp(90f * envelope * pulse * cfg.glowStrength, 0f, 200f);
        if (alpha <= 0) return;

        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        int band = h / 4;
        int rgb = 0xFF5FA8;
        int solid = (alpha << 24) | rgb;
        int clear = rgb; // alpha = 0

        ctx.fillGradient(0, 0, w, band, solid, clear);
        ctx.fillGradient(0, h - band, w, h, clear, solid);
    }
}
