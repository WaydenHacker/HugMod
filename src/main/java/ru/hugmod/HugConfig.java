package ru.hugmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Серверный конфиг: config/hugmod.json */
public final class HugConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    // ---- Триггеры ----
    /** Объятие по Shift рядом с игроком (без команд). */
    public boolean sneakTrigger = true;
    /** Дистанция для объятия по Shift (в блоках). */
    public double triggerRange = 2.2;
    /** Объятие по Shift + ПКМ на игрока. */
    public boolean shiftClick = true;
    /** Дистанция для /hug <ник> и Shift + ПКМ. */
    public double range = 4.0;
    /** Подсказка в action bar, когда рядом есть кого обнять. */
    public boolean autoHint = true;

    // ---- Тайминги ----
    public int cooldownSeconds = 8;
    /** Длительность анимации в тиках (20 тиков = 1 секунда). */
    public int durationTicks = 60;

    // ---- Эффекты ----
    public boolean particles = true;
    public boolean sounds = true;
    /** Замораживать игроков на время объятия. */
    public boolean lockMovement = true;
    /** Прерывать объятие, если кто-то получил урон. */
    public boolean interruptOnDamage = true;
    /** Весёлый подпрыгивающий финал. */
    public boolean hopAtEnd = true;

    /** Эффекты зелий после успешного объятия (пустой список = выключено). */
    public List<FinishEffect> finishEffects = new ArrayList<>();

    public Map<String, String> messages = new LinkedHashMap<>();

    public static final class FinishEffect {
        public String id = "minecraft:regeneration";
        public int seconds = 5;
        public int amplifier = 0;

        public FinishEffect() {}

        public FinishEffect(String id, int seconds, int amplifier) {
            this.id = id;
            this.seconds = seconds;
            this.amplifier = amplifier;
        }
    }

    private static final Map<String, String> DEFAULT_MESSAGES = new LinkedHashMap<>();
    static {
        DEFAULT_MESSAGES.put("hint", "&d❤ Присядь (Shift), чтобы обнять %player%");
        DEFAULT_MESSAGES.put("hugged-by-you", "&d❤ Ты обнял(а) &e%player%&d!");
        DEFAULT_MESSAGES.put("hugged-you", "&d❤ &e%player% &dобнимает тебя!");
        DEFAULT_MESSAGES.put("interrupted", "&7Объятие прервано.");
        DEFAULT_MESSAGES.put("usage", "&7Подойди к игроку и присядь (Shift), либо: &f/hug <игрок>&7, &f/hug toggle&7, &f/hug stats");
        DEFAULT_MESSAGES.put("not-found", "&cИгрок не найден.");
        DEFAULT_MESSAGES.put("self", "&cСебя обнять не получится, найди друга :)");
        DEFAULT_MESSAGES.put("too-far", "&c%player% слишком далеко, подойди ближе.");
        DEFAULT_MESSAGES.put("cooldown", "&cПодожди немного перед следующими объятиями.");
        DEFAULT_MESSAGES.put("disabled", "&c%player% не хочет, чтобы его обнимали.");
        DEFAULT_MESSAGES.put("busy", "&c%player% сейчас занят(а).");
        DEFAULT_MESSAGES.put("toggle-off", "&7Объятия отключены. Тебя больше никто не обнимет.");
        DEFAULT_MESSAGES.put("toggle-on", "&aОбъятия включены.");
        DEFAULT_MESSAGES.put("no-permission", "&cУ тебя нет прав.");
        DEFAULT_MESSAGES.put("reloaded", "&aКонфиг перезагружен.");
        DEFAULT_MESSAGES.put("players-only", "Эту команду может выполнять только игрок.");
        DEFAULT_MESSAGES.put("stats", "&d❤ Ты обнял(а): &e%given% &dраз, тебя обняли: &e%received% &dраз");
    }

    public String msg(String key) {
        String v = messages.get(key);
        if (v == null) v = DEFAULT_MESSAGES.getOrDefault(key, key);
        return v;
    }

    private void fillDefaults() {
        if (messages == null) messages = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : DEFAULT_MESSAGES.entrySet()) {
            messages.putIfAbsent(e.getKey(), e.getValue());
        }
        if (finishEffects == null) finishEffects = new ArrayList<>();
        triggerRange = Math.max(0.5, triggerRange);
        range = Math.max(0.5, range);
        cooldownSeconds = Math.max(0, cooldownSeconds);
        durationTicks = Math.max(20, durationTicks);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("hugmod.json");
    }

    public static HugConfig load() {
        HugConfig cfg = null;
        Path f = file();
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f)) {
                cfg = GSON.fromJson(r, HugConfig.class);
            } catch (Exception e) {
                HugMod.LOG.error("Не удалось прочитать hugmod.json, используются значения по умолчанию", e);
            }
        } else {
            cfg = new HugConfig();
            cfg.finishEffects.add(new FinishEffect("minecraft:regeneration", 5, 0));
        }
        if (cfg == null) cfg = new HugConfig();
        cfg.fillDefaults();
        cfg.save();
        return cfg;
    }

    public void save() {
        try {
            Files.createDirectories(file().getParent());
            try (Writer w = Files.newBufferedWriter(file())) {
                GSON.toJson(this, w);
            }
        } catch (IOException e) {
            HugMod.LOG.error("Не удалось сохранить hugmod.json", e);
        }
    }
}
