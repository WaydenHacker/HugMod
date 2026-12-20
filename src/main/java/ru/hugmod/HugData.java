package ru.hugmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Данные игроков: кто отключил объятия + статистика. Файл: config/hugmod-data.json */
public final class HugData {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public Set<String> disabled = new HashSet<>();
    public Map<String, Stats> stats = new HashMap<>();

    public static final class Stats {
        public int given;
        public int received;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("hugmod-data.json");
    }

    public static HugData load() {
        HugData d = null;
        Path f = file();
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f)) {
                d = GSON.fromJson(r, HugData.class);
            } catch (Exception e) {
                HugMod.LOG.error("Не удалось прочитать hugmod-data.json", e);
            }
        }
        if (d == null) d = new HugData();
        if (d.disabled == null) d.disabled = new HashSet<>();
        if (d.stats == null) d.stats = new HashMap<>();
        return d;
    }

    public synchronized void save() {
        try {
            Files.createDirectories(file().getParent());
            try (Writer w = Files.newBufferedWriter(file())) {
                GSON.toJson(this, w);
            }
        } catch (IOException e) {
            HugMod.LOG.error("Не удалось сохранить hugmod-data.json", e);
        }
    }

    public boolean isDisabled(UUID id) {
        return disabled.contains(id.toString());
    }

    /** @return true, если после вызова объятия включены */
    public boolean toggle(UUID id) {
        String s = id.toString();
        boolean nowEnabled;
        if (disabled.remove(s)) {
            nowEnabled = true;
        } else {
            disabled.add(s);
            nowEnabled = false;
        }
        save();
        return nowEnabled;
    }

    public Stats statsOf(UUID id) {
        return stats.computeIfAbsent(id.toString(), k -> new Stats());
    }

    public void recordHug(UUID giver, UUID receiver) {
        statsOf(giver).given++;
        statsOf(receiver).received++;
        save();
    }
}
