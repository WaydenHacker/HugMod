package ru.hugmod.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import ru.hugmod.net.HugStatePayload;

public class HugModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientConfig.load();

        ClientPlayNetworking.registerGlobalReceiver(HugStatePayload.ID, (payload, context) -> {
            if (payload.start()) {
                HugClientState.start(payload.a(), payload.b(), payload.total());
            } else {
                HugClientState.stop(payload.a(), payload.b());
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> HugClientState.tick());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> HugClientState.clear());
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> HugOverlay.render(ctx));
    }
}
