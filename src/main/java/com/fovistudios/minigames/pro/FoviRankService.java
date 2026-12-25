package com.fovistudios.minigames.pro;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/**
 * Sistema de rangos persistente para FoviStudios:
 * - Prefijo y color en Tabulador, sobre la cabeza (Scoreboard Teams) y en chat
 * - Persistencia en config/fovi_minigames/ranks.json
 * - Control de permisos por nivel
 */
public final class FoviRankService {
    public enum Rank {
        OWNER("owner", "OWNER", "§b", ChatFormatting.AQUA, 100),
        ADMIN("admin", "ADMIN", "§c", ChatFormatting.RED, 80),
        MOD("mod", "MOD", "§2", ChatFormatting.DARK_GREEN, 60),
        HELPER("helper", "HELPER", "§6", ChatFormatting.GOLD, 40),
        ROLEPLAYER("roleplayer", "ROLEPLAYER", "§5", ChatFormatting.DARK_PURPLE, 20),
        JUGADOR("jugador", "JUGADOR", "§a", ChatFormatting.GREEN, 0);

        public final String id;
        public final String displayName;
        public final String colorCode;
        public final ChatFormatting formatting;
        public final int level;

        Rank(String id, String displayName, String colorCode, ChatFormatting formatting, int level) {
            this.id = id;
            this.displayName = displayName;
            this.colorCode = colorCode;
            this.formatting = formatting;
            this.level = level;
        }

        public String prefix() {
            return colorCode + "§l[" + displayName + "] §r" + colorCode;
        }

        public String teamName() {
            // Orden alfabético en TAB: 0_owner, 1_admin, 2_mod, 3_helper, 4_roleplayer, 5_jugador
            return switch (this) {
                case OWNER -> "fovi_0_owner";
                case ADMIN -> "fovi_1_admin";
                case MOD -> "fovi_2_mod";
                case HELPER -> "fovi_3_helper";
                case ROLEPLAYER -> "fovi_4_rp";
                case JUGADOR -> "fovi_5_jugador";
            };
        }

        public static Rank fromString(String raw) {
            if (raw == null) return JUGADOR;
            String clean = raw.trim().toLowerCase(Locale.ROOT);
            for (Rank r : values()) {
                if (r.id.equals(clean) || r.displayName.equalsIgnoreCase(clean)) {
                    return r;
                }
            }
            return null;
        }
    }

    private static final Map<UUID, Rank> PLAYER_RANKS = new LinkedHashMap<>();
    private static boolean LOADED = false;

    private FoviRankService() {}

    private static Path getRanksFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("fovi_minigames").resolve("ranks.json");
    }

    public static void load() {
        if (LOADED) return;
        LOADED = true;
        PLAYER_RANKS.clear();
        try {
            Path file = getRanksFile();
            if (!Files.exists(file)) {
                save();
                return;
            }
            String content = Files.readString(file, StandardCharsets.UTF_8);
            for (String line : content.split("\n")) {
                String trimmed = line.trim();
                if (!trimmed.startsWith("\"") || !trimmed.contains(":")) continue;
                String[] parts = trimmed.split(":", 2);
                String key = parts[0].replace("\"", "").trim();
                String val = parts[1].replace("\"", "").replace(",", "").trim();
                try {
                    UUID id = UUID.fromString(key);
                    Rank r = Rank.fromString(val);
                    if (r != null) {
                        PLAYER_RANKS.put(id, r);
                    }
                } catch (IllegalArgumentException ignored) {
                }
            }
        } catch (IOException ignored) {
        }
    }

    public static void save() {
        try {
            Path file = getRanksFile();
            Files.createDirectories(file.getParent());
            StringBuilder sb = new StringBuilder("{\n");
            int i = 0;
            for (Map.Entry<UUID, Rank> entry : PLAYER_RANKS.entrySet()) {
                sb.append("  \"").append(entry.getKey()).append("\": \"").append(entry.getValue().id).append("\"");
                if (++i < PLAYER_RANKS.size()) sb.append(",");
                sb.append("\n");
            }
            sb.append("}\n");
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    public static Rank getRank(UUID uuid) {
        load();
        return PLAYER_RANKS.getOrDefault(uuid, Rank.JUGADOR);
    }

    public static boolean hasPermission(ServerPlayer player, Rank required) {
        if (player == null) return false;
        return getRank(player.getUUID()).level >= required.level;
    }

    public static void setRank(MinecraftServer server, ServerPlayer target, Rank rank) {
        if (target == null || rank == null) return;
        load();
        PLAYER_RANKS.put(target.getUUID(), rank);
        save();
        applyTeam(server, target, rank);
    }

    public static void ensureDefaultRank(MinecraftServer server, ServerPlayer player) {
        if (player == null) return;
        load();
        Rank rank = PLAYER_RANKS.computeIfAbsent(player.getUUID(), k -> {
            save();
            return Rank.JUGADOR;
        });
        applyTeam(server, player, rank);
    }

    public static void applyTeam(MinecraftServer server, ServerPlayer player, Rank rank) {
        if (server == null || player == null || rank == null) return;
        Scoreboard scoreboard = server.getScoreboard();
        for (Rank r : Rank.values()) {
            PlayerTeam existing = scoreboard.getPlayerTeam(r.teamName());
            if (existing == null) {
                existing = scoreboard.addPlayerTeam(r.teamName());
                existing.setPlayerPrefix(Component.literal(r.prefix()));
                existing.setColor(r.formatting);
            }
        }
        String scoreName = player.getScoreboardName();
        scoreboard.removePlayerFromTeam(scoreName);
        PlayerTeam targetTeam = scoreboard.getPlayerTeam(rank.teamName());
        if (targetTeam != null) {
            scoreboard.addPlayerToTeam(scoreName, targetTeam);
        }
        if (server.getPlayerList() != null) {
            server.getPlayerList().broadcastAll(
                new net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket(
                    net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME,
                    player
                )
            );
        }
    }

    public static Component formatChatMessage(ServerPlayer sender, String rawMessage) {
        Rank r = getRank(sender.getUUID());
        return Component.literal(r.prefix() + sender.getGameProfile().name() + " §8» §f" + rawMessage);
    }
}
