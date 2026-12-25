package com.fovistudios.minigames.pro;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Persistencia de mutes temporales en config/fovi_minigames/mutes.json.
 */
public final class FoviModerationService {
    private static final Map<UUID, Long> MUTES_UNTIL_EPOCH_MS = new LinkedHashMap<>();
    private static boolean LOADED = false;

    private FoviModerationService() {}

    private static Path getMutesFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("fovi_minigames").resolve("mutes.json");
    }

    public static void load() {
        if (LOADED) return;
        LOADED = true;
        MUTES_UNTIL_EPOCH_MS.clear();
        try {
            Path file = getMutesFile();
            if (!Files.exists(file)) return;
            for (String line : Files.readString(file, StandardCharsets.UTF_8).split("\n")) {
                String trimmed = line.trim();
                if (!trimmed.startsWith("\"") || !trimmed.contains(":")) continue;
                String[] parts = trimmed.split(":", 2);
                String key = parts[0].replace("\"", "").trim();
                String val = parts[1].replace("\"", "").replace(",", "").trim();
                try {
                    UUID uuid = UUID.fromString(key);
                    long until = Long.parseLong(val);
                    if (until > System.currentTimeMillis()) {
                        MUTES_UNTIL_EPOCH_MS.put(uuid, until);
                    }
                } catch (IllegalArgumentException ignored) {
                }
            }
        } catch (IOException ignored) {
        }
    }

    public static void save() {
        try {
            Path file = getMutesFile();
            Files.createDirectories(file.getParent());
            StringBuilder sb = new StringBuilder("{\n");
            int i = 0;
            for (Map.Entry<UUID, Long> e : MUTES_UNTIL_EPOCH_MS.entrySet()) {
                sb.append("  \"").append(e.getKey()).append("\": ").append(e.getValue());
                if (++i < MUTES_UNTIL_EPOCH_MS.size()) sb.append(",");
                sb.append("\n");
            }
            sb.append("}\n");
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    public static void mute(UUID uuid, int seconds) {
        load();
        long until = System.currentTimeMillis() + Math.max(5, seconds) * 1000L;
        MUTES_UNTIL_EPOCH_MS.put(uuid, until);
        save();
    }

    public static boolean unmute(UUID uuid) {
        load();
        boolean removed = MUTES_UNTIL_EPOCH_MS.remove(uuid) != null;
        if (removed) save();
        return removed;
    }

    public static long getRemainingSeconds(UUID uuid) {
        load();
        Long until = MUTES_UNTIL_EPOCH_MS.get(uuid);
        if (until == null) return 0;
        long remMs = until - System.currentTimeMillis();
        if (remMs <= 0) {
            MUTES_UNTIL_EPOCH_MS.remove(uuid);
            save();
            return 0;
        }
        return (remMs + 999L) / 1000L;
    }

    public static void pruneExpired() {
        load();
        long now = System.currentTimeMillis();
        boolean changed = false;
        Iterator> it = MUTES_UNTIL_EPOCH_MS.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue() <= now) {
                it.remove();
                changed = true;
            }
        }
        if (changed) save();
    }
}
