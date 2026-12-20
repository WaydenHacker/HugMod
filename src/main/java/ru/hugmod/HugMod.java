package ru.hugmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.hugmod.net.HugStatePayload;

public class HugMod implements ModInitializer {
    public static final String MOD_ID = "hugmod";
    public static final Logger LOG = LoggerFactory.getLogger("HugMod");

    private static HugConfig config;
    private static HugData data;
    private static HugManager manager;

    public static HugConfig config() { return config; }
    public static HugData data() { return data; }
    public static HugManager manager() { return manager; }

    public static void reloadConfig() {
        config = HugConfig.load();
    }

    @Override
    public void onInitialize() {
        config = HugConfig.load();
        data = HugData.load();

        PayloadTypeRegistry.playS2C().register(HugStatePayload.ID, HugStatePayload.CODEC);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                HugCommand.register(dispatcher));

        ServerLifecycleEvents.SERVER_STARTED.register(server -> manager = new HugManager(server));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (manager != null) manager.endAll();
            data.save();
            manager = null;
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (manager != null) manager.tick();
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (manager != null) manager.onQuit(handler.player);
        });

        // Shift + ПКМ по игроку
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() || hand != Hand.MAIN_HAND) return ActionResult.PASS;
            if (!config.shiftClick || manager == null) return ActionResult.PASS;
            if (!(player instanceof ServerPlayerEntity a) || !(entity instanceof ServerPlayerEntity b)) {
                return ActionResult.PASS;
            }
            if (!a.isSneaking()) return ActionResult.PASS;
            manager.tryHug(a, b, config.range);
            return ActionResult.SUCCESS;
        });

        // Урон прерывает объятие
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (manager != null && entity instanceof ServerPlayerEntity p) {
                manager.onDamage(p, amount);
            }
            return true;
        });

        LOG.info("HugMod загружен: обнимайтесь на здоровье!");
    }
}
