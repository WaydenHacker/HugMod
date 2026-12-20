package ru.hugmod.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import ru.hugmod.HugMod;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Клиентские настройки: config/hugmod-client.json */
public final class ClientConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ClientConfig instance = new ClientConfig();

    /** Анимация поз (руки, наклон головы). */
    public boolean animation = true;
    /** Розовое свечение по краям экрана во время объятия. */
    public boolean screenGlow = true;
    /** Сила свечения, 0.0 - 2.0 */
    public float glowStrength = 1.0f;

    public static ClientConfig get() {
        return instance;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("hugmod-client.json");
    }

    public static void load() {
        Path f = file();
        ClientConfig cfg = null;
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f)) {
                cfg = GSON.fromJson(r, ClientConfig.class);
            } catch (Exception e) {
                HugMod.LOG.error("Не удалось прочитать hugmod-client.json", e);
            }
        }
        if (cfg == null) cfg = new ClientConfig();
        cfg.glowStrength = Math.max(0f, Math.min(2f, cfg.glowStrength));
        instance = cfg;
        try {
            Files.createDirectories(f.getParent());
            try (Writer w = Files.newBufferedWriter(f)) {
                GSON.toJson(cfg, w);
            }
        } catch (Exception e) {
            HugMod.LOG.error("Не удалось сохранить hugmod-client.json", e);
        }
    }
}
