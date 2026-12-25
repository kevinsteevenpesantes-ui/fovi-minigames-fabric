package com.fovistudios.minigames.pro;
import com.fovistudios.minigames.pro.FoviModerationService;
import java.net.SocketAddress;
import java.util.Date;
import net.minecraft.server.players.IpBanList;
import net.minecraft.server.players.IpBanListEntry;
import net.minecraft.server.players.NameMap;
import net.minecraft.server.players.UserBanList;
import net.minecraft.server.players.UserBanListEntry;
import com.fovistudios.minigames.pro.FoviRankService;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.commands.arguments.EntityArgument;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.util.Brightness;
import com.fovistudios.minigames.pro.FoviStudioServices;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import java.util.Collection;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public final class FoviModerationCommands {
    private FoviModerationCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("rango")
            .then(Commands.literal("lista").executes(ctx -> {
                ctx.getSource().sendSuccess(() -> Component.literal(
                    "§6§lRangos FoviStudios: §b§lOWNER §8| §c§lADMIN §8| §2§lMOD §8| §6§lHELPER §8| §5§lROLEPLAYER §8| §a§lJUGADOR"
                ), false);
                return 1;
            .then(Commands.literal("info")
                .then(Commands.argument("jugador", EntityArgument.player()).executes(ctx -> {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
                    FoviRankService.Rank r = FoviRankService.getRank(target.getUUID());
                    ctx.getSource().sendSuccess(() -> Component.literal(
                        "§eRango de §f" + target.getScoreboardName() + "§e: " + r.prefix() + r.displayName
                    ), false);
                    return 1;
            .then(Commands.literal("set")
                .requires(source -> {
                    ServerPlayer sp = source.getPlayer();
                    if (sp == null) return true;
                    if (source.getServer() != null && source.getServer().getPlayerList().isOp(sp.nameAndId())) return true;
                    return FoviRankService.hasPermission(sp, FoviRankService.Rank.ADMIN);
                })
                .then(Commands.argument("jugador", EntityArgument.player())
                    .then(Commands.argument("rol", StringArgumentType.word()).executes(ctx -> {
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
                        String rolRaw = StringArgumentType.getString(ctx, "rol");
                        FoviRankService.Rank r = FoviRankService.Rank.fromString(rolRaw);
                        if (r == null) {
                            ctx.getSource().sendFailure(Component.literal("§cRango invalido. Usa: owner, admin, mod, helper, roleplayer, jugador"));
                            return 0;
                        }
                        ServerPlayer actor = ctx.getSource().getPlayer();
                        boolean actorIsOp = actor != null && ctx.getSource().getServer() != null
                            && ctx.getSource().getServer().getPlayerList().isOp(actor.nameAndId());
                        if (actor != null && r == FoviRankService.Rank.OWNER
                            && !actorIsOp
                            && !FoviRankService.hasPermission(actor, FoviRankService.Rank.OWNER)) {
                            ctx.getSource().sendFailure(Component.literal("§cSolo un §b§lOWNER §co jugador con OP puede asignar Owner."));
                            return 0;
                        }
                        FoviRankService.setRank(ctx.getSource().getServer(), target, r);
                        ctx.getSource().sendSuccess(() -> Component.literal(
                            "§aRango actualizado: §f" + target.getScoreboardName() + " §aahora es " + r.prefix() + r.displayName
                        ), true);
                        target.sendSystemMessage(Component.literal("§aTu nuevo rango es: " + r.prefix() + r.displayName));
                        return 1;

        
        dispatcher.register(Commands.literal("kick")
            .requires(source -> {
                ServerPlayer sp = source.getPlayer();
                if (sp == null) return true;
                if (source.getServer() != null && source.getServer().getPlayerList().isOp(sp.nameAndId())) return true;
                return FoviRankService.hasPermission(sp, FoviRankService.Rank.MOD);
            })
            .then(Commands.argument("jugador", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
                    target.connection.disconnect(Component.literal("§cHas sido expulsado por el staff de FoviStudios."));
                    ctx.getSource().sendSuccess(() -> Component.literal("§eJugador expulsado: §f" + target.getScoreboardName()), true);
                    return 1;

        dispatcher.register(Commands.literal("ban")
            .requires(source -> {
                ServerPlayer sp = source.getPlayer();
                if (sp == null) return true;
                if (source.getServer() != null && source.getServer().getPlayerList().isOp(sp.nameAndId())) return true;
                return FoviRankService.hasPermission(sp, FoviRankService.Rank.ADMIN);
            })
            .then(Commands.argument("jugador", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
                    UserBanList bans = ctx.getSource().getServer().getPlayerList().getBans();
                    UserBanListEntry entry = new UserBanListEntry(target.nameAndId(), new Date(), "FoviStudios", null, "Baneado por staff");
                    bans.add(entry);
                    target.connection.disconnect(Component.literal("§cHas sido baneado del servidor."));
                    ctx.getSource().sendSuccess(() -> Component.literal("§cJugador baneado: §f" + target.getScoreboardName()), true);
                    return 1;

        dispatcher.register(Commands.literal("ban-ip")
            .requires(source -> {
                ServerPlayer sp = source.getPlayer();
                if (sp == null) return true;
                if (source.getServer() != null && source.getServer().getPlayerList().isOp(sp.nameAndId())) return true;
                return FoviRankService.hasPermission(sp, FoviRankService.Rank.ADMIN);
            })
            .then(Commands.argument("jugador", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
                    SocketAddress addr = target.connection.getRemoteAddress();
                    String ip = addr != null ? addr.toString().replaceFirst("^/", "").split(":")[0] : "";
                    if (ip.isBlank()) {
                        ctx.getSource().sendFailure(Component.literal("§cNo se pudo obtener la IP del jugador."));
                        return 0;
                    }
                    IpBanList ipBans = ctx.getSource().getServer().getPlayerList().getIpBans();
                    IpBanListEntry entry = new IpBanListEntry(ip, new Date(), "FoviStudios", null, "IP baneada por staff");
                    ipBans.add(entry);
                    target.connection.disconnect(Component.literal("§cTu IP ha sido baneada del servidor."));
                    ctx.getSource().sendSuccess(() -> Component.literal("§cIP baneada para §f" + target.getScoreboardName() + " §c(" + ip + ")"), true);
                    return 1;

        dispatcher.register(Commands.literal("mute")
            .requires(source -> {
                ServerPlayer sp = source.getPlayer();
                if (sp == null) return true;
                if (source.getServer() != null && source.getServer().getPlayerList().isOp(sp.nameAndId())) return true;
                return FoviRankService.hasPermission(sp, FoviRankService.Rank.HELPER);
            })
            .then(Commands.argument("jugador", EntityArgument.player())
                .then(Commands.argument("duracion", StringArgumentType.word()).executes(ctx -> {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
                    String raw = StringArgumentType.getString(ctx, "duracion");
                    int sec = foviParseDurationSeconds(raw, 300);
                    ServerPlayer actor = ctx.getSource().getPlayer();
                    boolean isOp = actor != null && ctx.getSource().getServer() != null
                        && ctx.getSource().getServer().getPlayerList().isOp(actor.nameAndId());
                    if (actor != null && !isOp) {
                        FoviRankService.Rank r = FoviRankService.getRank(actor.getUUID());
                        if (r == FoviRankService.Rank.HELPER && sec > 15 * 60) {
                            ctx.getSource().sendFailure(Component.literal("§cHelper solo puede mutear hasta 15m."));
                            return 0;
                        }
                        if (r == FoviRankService.Rank.MOD && sec > 24 * 3600) {
                            ctx.getSource().sendFailure(Component.literal("§cMod solo puede mutear hasta 24h."));
                            return 0;
                        }
                    }
                    FoviModerationService.mute(target.getUUID(), sec);
                    String label = foviFormatDuration(sec);
                    ctx.getSource().sendSuccess(() -> Component.literal("§eJugador muteado: §f" + target.getScoreboardName() + " §epor §f" + label), true);
                    target.sendSystemMessage(Component.literal("§cHas sido muteado por §f" + label + "§c."));
                    return 1;

        dispatcher.register(Commands.literal("unmute")
            .requires(source -> {
                ServerPlayer sp = source.getPlayer();
                if (sp == null) return true;
                if (source.getServer() != null && source.getServer().getPlayerList().isOp(sp.nameAndId())) return true;
                return FoviRankService.hasPermission(sp, FoviRankService.Rank.HELPER);
            })
            .then(Commands.argument("jugador", EntityArgument.player()).executes(ctx -> {
                ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
                boolean removed = FoviModerationService.unmute(target.getUUID());
                if (!removed) {
                    ctx.getSource().sendFailure(Component.literal("§eEse jugador no estaba muteado."));
                    return 0;
                }
                ctx.getSource().sendSuccess(() -> Component.literal("§aMute retirado a §f" + target.getScoreboardName()), true);
                target.sendSystemMessage(Component.literal("§aYa puedes volver a hablar en el chat."));
                return 1;

        dispatcher.register(Commands.literal("tnttag")
                .then(Commands.literal("comenzar").executes(ctx -> {
                    FOVI_TNT_ROUND_MAX_SEC = 30;

                    ServerLevel level = ctx.getSource().getLevel();
                    List<ServerPlayer> players = new ArrayList<>(level.players());
                    FoviStudioServices.updateTntBossBar(level.getServer(), tntActive, tntRound, tntAlive.size(), (tntRoundTicks + 19) / 20, FOVI_TNT_ROUND_MAX_SEC);
        if (tntActive) { broadcast(level.getServer(), "§eYa hay una partida de TNT Tag en curso."); } else { startTntRound(level, players, 1); }
                    return 1;
                })
                .then(Commands.argument("duracion", StringArgumentType.word()).executes(ctx -> {
                    FOVI_TNT_ROUND_MAX_SEC = foviParseDurationSeconds(StringArgumentType.getString(ctx, "duracion"), 30);

                    ServerLevel level = ctx.getSource().getLevel();
                    List<ServerPlayer> players = new ArrayList<>(level.players());
                    FoviStudioServices.updateTntBossBar(level.getServer(), tntActive, tntRound, tntAlive.size(), (tntRoundTicks + 19) / 20, FOVI_TNT_ROUND_MAX_SEC);
        if (tntActive) { broadcast(level.getServer(), "§eYa hay una partida de TNT Tag en curso."); } else { startTntRound(level, players, 1); }
                    return 1;
                .then(Commands.literal("detener").executes(ctx -> {
                    tntActive = false;
                    tntRound = 0;
                    tntCarrierTicks.clear();
                    tntAlive.clear();
                    showScreenBanner(ctx.getSource().getServer(), "§c§lTNT TAG", "§fHa terminado");
                    broadcast(ctx.getSource().getServer(), "§c§lTNT Tag detenido.");
                    return 1;
            );

            dispatcher.register(Commands.literal("escondite")
                .then(Commands.literal("comenzar").executes(ctx -> {
                    FOVI_HIDE_MAX_TICKS = 7 * 60 * 20;
                    FOVI_HIDE_TICKS = 0;

                    ServerPlayer p = ctx.getSource().getPlayer();
                    if (p != null) {
                        applyDisguise(p.level(), p, Blocks.OAK_LOG.defaultBlockState());
                        showScreenBanner(p.level().getServer(), "§a§lESCONDITE", "§eHa comenzado (" + foviFormatDuration(FOVI_HIDE_MAX_TICKS / 20) + ")");
                        p.sendSystemMessage(Component.literal("§6[FoviStudios] §a§lEscondite ha comenzado §r§f(" + foviFormatDuration(FOVI_HIDE_MAX_TICKS / 20) + "). Clic derecho en un bloque para cambiar disfraz."));
                    }
                    return 1;
                })
                .then(Commands.argument("duracion", StringArgumentType.word()).executes(ctx -> {
                    int _durSec = foviParseDurationSeconds(StringArgumentType.getString(ctx, "duracion"), 7 * 60);
                    FOVI_HIDE_MAX_TICKS = _durSec * 20;
                    FOVI_HIDE_TICKS = 0;

                    ServerPlayer p = ctx.getSource().getPlayer();
                    if (p != null) {
                        applyDisguise(p.level(), p, Blocks.OAK_LOG.defaultBlockState());
                        showScreenBanner(p.level().getServer(), "§a§lESCONDITE", "§eHa comenzado (" + foviFormatDuration(FOVI_HIDE_MAX_TICKS / 20) + ")");
                        p.sendSystemMessage(Component.literal("§6[FoviStudios] §a§lEscondite ha comenzado §r§f(" + foviFormatDuration(FOVI_HIDE_MAX_TICKS / 20) + "). Clic derecho en un bloque para cambiar disfraz."));
                    }
                    return 1;
                .then(Commands.literal("detener").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    for (UUID id : new ArrayList<>(disguiseDisplays.keySet())) {
                        clearDisguise(level, id);
                    }
                    List<String> _hWinners = collectActiveWinnerNames(ctx.getSource().getServer(), hiderDisguises.keySet());
                    restoreAllPlayersVisibility(ctx.getSource().getServer());
                    showScreenBanner(ctx.getSource().getServer(), "§6§lESCONDITE TERMINADO", "§a§lGanadores anunciados");
                    broadcastWinners(ctx.getSource().getServer(), "ESCONDITE", _hWinners);
                    broadcast(ctx.getSource().getServer(), "§c§lEscondite detenido. §r§aSkins restauradas.");
                    return 1;
            );

    }
}
