package com.fovistudios.minigames.pro;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffects;

/**
 * Servicios de nivel estudio para FoviStudios:
 * - BossBar en vivo para TNT Tag y Escondite
 * - Config JSON editable en config/fovi_minigames/loot.json
 * - Telemetría local de partidas en logs/fovi_minigames_history.jsonl
 * - Limpieza segura de efectos y visibilidad
 */
public final class FoviStudioServices {
    private static final ServerBossEvent TNT_BOSS_BAR = new ServerBossEvent(
        UUID.randomUUID(),
        Component.literal("§c§lTNT TAG §7— §fEsperando inicio"),
        BossEvent.BossBarColor.RED,
        BossEvent.BossBarOverlay.NOTCHED_10
    );

    private static final ServerBossEvent HIDE_BOSS_BAR = new ServerBossEvent(
        UUID.randomUUID(),
        Component.literal("§a§lESCONDITE §7— §fEsperando inicio"),
        BossEvent.BossBarColor.GREEN,
        BossEvent.BossBarOverlay.NOTCHED_12
    );

    private FoviStudioServices() {}

    public static void ensureDefaultConfig() {
        try {
            Path configDir = FabricLoader.getInstance().getConfigDir().resolve("fovi_minigames");
            Files.createDirectories(configDir);
            Path lootFile = configDir.resolve("loot.json");
            if (!Files.exists(lootFile)) {
                String defaultJson = """
                    {
                      "version": 1,
                      "allowEnchantedGoldenApple": false,
                      "hgClassicMinItems": 5,
                      "hgClassicMaxItems": 8,
                      "supplyDropMinItems": 6,
                      "supplyDropMaxItems": 9,
                      "goldenAppleCountInDrop": 4
                    }
                    """.stripIndent();
                Files.writeString(lootFile, defaultJson, StandardCharsets.UTF_8);
            }
        } catch (IOException ignored) {
        }
    }

    public static void updateTntBossBar(MinecraftServer server, boolean active, int round, int alive, int remainingSec, int maxSec) {
        if (server == null) return;
        if (!active) {
            TNT_BOSS_BAR.setVisible(false);
            TNT_BOSS_BAR.removeAllPlayers();
            return;
        }
        float progress = maxSec <= 0 ? 0.0f : Math.max(0.0f, Math.min(1.0f, remainingSec / (float) maxSec));
        TNT_BOSS_BAR.setProgress(progress);
        TNT_BOSS_BAR.setName(Component.literal(
            "§c§lTNT TAG §8| §eRonda " + round + " §8| §aVivos: " + alive + " §8| §f" + remainingSec + "s"
        ));
        TNT_BOSS_BAR.setVisible(true);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (!TNT_BOSS_BAR.getPlayers().contains(sp)) {
                TNT_BOSS_BAR.addPlayer(sp);
            }
        }
    }

    public static void updateHideBossBar(MinecraftServer server, boolean active, int hiders, int remainingSec, int maxSec) {
        if (server == null) return;
        if (!active) {
            HIDE_BOSS_BAR.setVisible(false);
            HIDE_BOSS_BAR.removeAllPlayers();
            return;
        }
        float progress = maxSec <= 0 ? 0.0f : Math.max(0.0f, Math.min(1.0f, remainingSec / (float) maxSec));
        HIDE_BOSS_BAR.setProgress(progress);
        int mins = Math.max(0, remainingSec / 60);
        int secs = Math.max(0, remainingSec % 60);
        String timeStr = String.format("%d:%02d", mins, secs);
        HIDE_BOSS_BAR.setName(Component.literal(
            "§a§lESCONDITE §8| §eEscondidos: " + hiders + " §8| §fTiempo: " + timeStr
        ));
        HIDE_BOSS_BAR.setVisible(true);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (!HIDE_BOSS_BAR.getPlayers().contains(sp)) {
                HIDE_BOSS_BAR.addPlayer(sp);
            }
        }
    }

    public static void clearAllBossBarsAndEffects(MinecraftServer server) {
        TNT_BOSS_BAR.setVisible(false);
        TNT_BOSS_BAR.removeAllPlayers();
        HIDE_BOSS_BAR.setVisible(false);
        HIDE_BOSS_BAR.removeAllPlayers();
        if (server == null) return;
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.setInvisible(false);
            sp.removeEffect(MobEffects.GLOWING);
        }
    }

    public static void recordMatchResult(String gameName, Collection<String> winners) {
        try {
            Path logDir = FabricLoader.getInstance().getGameDir().resolve("logs");
            Files.createDirectories(logDir);
            Path logFile = logDir.resolve("fovi_minigames_history.jsonl");
            List<String> clean = winners == null ? List.of() : winners.stream()
                .filter(w -> w != null && !w.isBlank())
                .map(w -> w.replace("\"", ""))
                .toList();
            String joined = String.join("\",\"", clean);
            String line = "{\"timestamp\":\"" + Instant.now().toString()
                + "\",\"game\":\"" + gameName.replace("\"", "")
                + "\",\"winners\":[" + (clean.isEmpty() ? "" : "\"" + joined + "\"") + "]}\n";
            Files.writeString(logFile, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }
}
