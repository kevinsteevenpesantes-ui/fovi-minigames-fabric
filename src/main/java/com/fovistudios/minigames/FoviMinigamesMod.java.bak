package com.fovistudios.minigames;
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
import net.minecraft.commands.CommandSourceStack;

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
import net.minecraft.commands.Commands;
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

public class FoviMinigamesMod implements ModInitializer {

    private static final Map<UUID, Long> FOVI_TNT_PASS_COOLDOWN_MS = new HashMap<>();
    private static int FOVI_HIDE_TICKS = 0;
    private static int FOVI_HIDE_MAX_TICKS = 7 * 60 * 20;
    private static int FOVI_TNT_ROUND_MAX_SEC = 30;
    private static int FOVI_QOL_TICK = 0;

    public static final String MOD_ID = "fovi_minigames";

    private static final Random RNG = new Random();
    private static final Set<BlockPos> FILLED_HG_CHESTS = new HashSet<>();
    private static final Set<BlockPos> FILLED_DROP_CHESTS = new HashSet<>();

    private static final Map<UUID, UUID> disguiseDisplays = new HashMap<>();
    private static final Map<UUID, BlockState> hiderDisguises = new HashMap<>();

    private static boolean tntActive = false;
    private static int tntRound = 0;
    private static int tntRoundTicks = 0;
    private static int lastAnnouncedSec = -1;
    private static final Map<UUID, Integer> tntCarrierTicks = new HashMap<>();
    private static final Set<UUID> tntAlive = new HashSet<>();

    @Override
    public void onInitialize() {
        FoviStudioServices.ensureDefaultConfig();
        FoviRankService.load();
        FoviModerationService.load();
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            FoviStudioServices.clearAllBossBarsAndEffects(server);
        });
        registerCommands();
        registerHooks();
        registerDisconnectCleanup();
    }

        registerRankHooks();
    }

    private void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("minijuegos")
                .then(Commands.literal("comandos").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayer();
                    if (p != null) {
                        p.sendSystemMessage(Component.literal("§6[FoviStudios] §fComandos: /tnttag comenzar|detener, /escondite comenzar|detener, /hg cofre, /drop lanzar"));
                    }
                    return 1;
                }))
            );

            
        dispatcher.register(Commands.literal("rango")
            .then(Commands.literal("lista").executes(ctx -> {
                ctx.getSource().sendSuccess(() -> Component.literal(
                    "§6§lRangos FoviStudios: §b§lOWNER §8| §c§lADMIN §8| §2§lMOD §8| §6§lHELPER §8| §5§lROLEPLAYER §8| §a§lJUGADOR"
                ), false);
                return 1;
            }))
            .then(Commands.literal("info")
                .then(Commands.argument("jugador", EntityArgument.player()).executes(ctx -> {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
                    FoviRankService.Rank r = FoviRankService.getRank(target.getUUID());
                    ctx.getSource().sendSuccess(() -> Component.literal(
                        "§eRango de §f" + target.getScoreboardName() + "§e: " + r.prefix() + r.displayName
                    ), false);
                    return 1;
                })))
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
                    }))))
        );

        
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
                })));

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
                })));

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
                })));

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
                }))));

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
                })))
                .then(Commands.literal("detener").executes(ctx -> {
                    tntActive = false;
                    tntRound = 0;
                    tntCarrierTicks.clear();
                    tntAlive.clear();
                    showScreenBanner(ctx.getSource().getServer(), "§c§lTNT TAG", "§fHa terminado");
                    broadcast(ctx.getSource().getServer(), "§c§lTNT Tag detenido.");
                    return 1;
                }))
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
                })))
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
                }))
            );

            dispatcher.register(Commands.literal("hg")
                .then(Commands.literal("cofre").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayer();
                    if (p != null) {
                        ItemStack chestItem = createChestItem(false);
                        p.getInventory().add(chestItem);
                        BlockPos targetPos = p.blockPosition().relative(p.getDirection());
                        if (p.level().getBlockState(targetPos).isAir()) {
                            p.level().setBlockAndUpdate(targetPos, Blocks.CHEST.defaultBlockState());
                            fillChestAt(p.level(), targetPos, false);
                        }
                        p.sendSystemMessage(Component.literal("§6[FoviStudios] §fCofre HG entregado con loot aleatorio de Hunger Games."));
                    }
                    return 1;
                }))
            );

            dispatcher.register(Commands.literal("drop")
                .then(Commands.literal("lanzar").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayer();
                    if (p != null) {
                        ServerLevel level = p.level();
                        BlockPos base = p.blockPosition().relative(p.getDirection(), 3);
                        BlockPos dropPos = base;
                        level.setBlockAndUpdate(dropPos, Blocks.CHEST.defaultBlockState());
                        fillChestAt(level, dropPos, true);
                        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, dropPos.getX() + 0.5, dropPos.getY() + 1.0, dropPos.getZ() + 0.5, 25, 0.4, 0.8, 0.4, 0.02);
                        level.playSound(null, dropPos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.2f, 1.2f);
                        showScreenBanner(ctx.getSource().getServer(), "§b§lSUPPLY DROP", "§fEn X=" + dropPos.getX() + " Y=" + dropPos.getY() + " Z=" + dropPos.getZ());
                        broadcast(ctx.getSource().getServer(), "§b§lSupply Drop lanzado §r§fen X=" + dropPos.getX() + " Y=" + dropPos.getY() + " Z=" + dropPos.getZ());
                    }
                    return 1;
        )))))));
    }
    }
    }
    }

        private void registerRankHooks() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            FoviRankService.ensureDefaultRank(server, handler.player);
        });
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
            if (sender != null && sender.level() != null && sender.level().getServer() != null) {
                long muteRem = FoviModerationService.getRemainingSeconds(sender.getUUID());
                if (muteRem > 0) {
                    sender.sendSystemMessage(Component.literal("§cEstas muteado. Tiempo restante: §f" + foviFormatDuration((int) Math.min(Integer.MAX_VALUE, muteRem))));
                    return false;
                }
                Component formatted = FoviRankService.formatChatMessage(sender, message.signedContent());
                for (ServerPlayer sp : sender.level().getServer().getPlayerList().getPlayers()) {
                    sp.sendSystemMessage(formatted);
                }
                return false;
            }
            return true;
        });
    }

    private void registerDisconnectCleanup() {

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer player = handler.player;
            UUID id = player.getUUID();
            tntCarrierTicks.remove(id);
            tntAlive.remove(id);
            FOVI_TNT_PASS_COOLDOWN_MS.remove(id);
            clearDisguise(player.level(), id);
            player.setInvisible(false);
        });
    }

    private void registerHooks() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClientSide() && world instanceof ServerLevel serverLevel) {
                BlockPos pos = hitResult.getBlockPos();
                BlockState state = serverLevel.getBlockState(pos);

                if (player instanceof ServerPlayer sp && hiderDisguises.containsKey(sp.getUUID()) && !state.isAir()) {
                    applyDisguise(serverLevel, sp, state);
                    foviSendActionBar(sp, "§aDisfraz actualizado: §e" + state.getBlock().getName().getString());
                }

                if (state.getBlock() instanceof ChestBlock) {
                    ItemStack held = player.getItemInHand(hand);
                    CustomData data = held.get(DataComponents.CUSTOM_DATA);
                    boolean isDropItem = data != null && data.copyTag().getBoolean("FoviDropChest").orElse(false);
                    boolean isHgItem = data != null && data.copyTag().getBoolean("FoviHgChest").orElse(false);

                    BlockEntity be = serverLevel.getBlockEntity(pos);
                    String customName = (be instanceof ChestBlockEntity chest && chest.getCustomName() != null)
                        ? chest.getCustomName().getString()
                        : "";

                    if (isDropItem || customName.contains("Drop") || customName.contains("Supply")) {
                        BlockPos target = pos.relative(hitResult.getDirection());
                        if (!FILLED_DROP_CHESTS.contains(target)) {
                            fillChestAt(serverLevel, target, true);
                        }
                        if (!FILLED_DROP_CHESTS.contains(pos)) {
                            fillChestAt(serverLevel, pos, true);
                        }
                    } else if (isHgItem || customName.contains("HG") || customName.contains("Fovi")) {
                        BlockPos target = pos.relative(hitResult.getDirection());
                        if (!FILLED_HG_CHESTS.contains(target)) {
                            fillChestAt(serverLevel, target, false);
                        }
                        if (!FILLED_HG_CHESTS.contains(pos)) {
                            fillChestAt(serverLevel, pos, false);
                        }
                    }
                }
            }
            return InteractionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClientSide() && world instanceof ServerLevel serverLevel && tntActive) {
                if (player instanceof ServerPlayer attacker && entity instanceof ServerPlayer target) {
                    passTnt(serverLevel, attacker, target);
                }
            }
            return InteractionResult.PASS;
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerLevel overworld = server.overworld();
            if (overworld != null) {
                tickTntTag(server, overworld);
                syncDisguises(server);
                foviTickQol(server, overworld);
            }
        });
    }

    private static void broadcast(MinecraftServer server, String msg) {
        if (server == null) return;
        Component text = Component.literal("§6[FoviStudios] §f" + msg);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.sendSystemMessage(text);
        }
    }

    private static ItemStack createChestItem(boolean upgradedDrop) {
        ItemStack stack = new ItemStack(Items.CHEST, 1);
        stack.set(
            DataComponents.CUSTOM_NAME,
            Component.literal(upgradedDrop ? "§bSupply Drop FoviStudios" : "§cCofre HG FoviStudios")
        );
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(upgradedDrop ? "FoviDropChest" : "FoviHgChest", true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    private static List<ItemStack> rollClassicHgLoot() {
        List<ItemStack> pool = new ArrayList<>();
        pool.add(new ItemStack(Items.WOODEN_SWORD, 1));
        pool.add(new ItemStack(Items.STONE_SWORD, 1));
        pool.add(new ItemStack(Items.STONE_AXE, 1));
        pool.add(new ItemStack(Items.BOW, 1));
        pool.add(new ItemStack(Items.ARROW, 12));
        pool.add(new ItemStack(Items.FISHING_ROD, 1));
        pool.add(new ItemStack(Items.SHIELD, 1));
        pool.add(new ItemStack(Items.LEATHER_HELMET, 1));
        pool.add(new ItemStack(Items.LEATHER_CHESTPLATE, 1));
        pool.add(new ItemStack(Items.LEATHER_LEGGINGS, 1));
        pool.add(new ItemStack(Items.LEATHER_BOOTS, 1));
        pool.add(new ItemStack(Items.CHAINMAIL_HELMET, 1));
        pool.add(new ItemStack(Items.CHAINMAIL_BOOTS, 1));
        pool.add(new ItemStack(Items.COOKED_BEEF, 5));
        pool.add(new ItemStack(Items.BREAD, 8));
        pool.add(new ItemStack(Items.APPLE, 4));
        pool.add(new ItemStack(Items.OAK_PLANKS, 16));
        pool.add(new ItemStack(Items.FLINT_AND_STEEL, 1));
        pool.add(new ItemStack(Items.SNOWBALL, 8));
        Collections.shuffle(pool, RNG);
        int count = 5 + RNG.nextInt(4);
        return new ArrayList<>(pool.subList(0, Math.min(count, pool.size())));
    }

    private static List<ItemStack> rollUpgradedDropLoot() {
        List<ItemStack> pool = new ArrayList<>();
        pool.add(new ItemStack(Items.IRON_SWORD, 1));
        pool.add(new ItemStack(Items.DIAMOND_SWORD, 1));
        pool.add(new ItemStack(Items.DIAMOND_AXE, 1));
        pool.add(new ItemStack(Items.BOW, 1));
        pool.add(new ItemStack(Items.CROSSBOW, 1));
        pool.add(new ItemStack(Items.ARROW, 24));
        pool.add(new ItemStack(Items.GOLDEN_APPLE, 4));
        pool.add(new ItemStack(Items.IRON_CHESTPLATE, 1));
        pool.add(new ItemStack(Items.DIAMOND_HELMET, 1));
        pool.add(new ItemStack(Items.DIAMOND_LEGGINGS, 1));
        pool.add(new ItemStack(Items.DIAMOND_BOOTS, 1));
        pool.add(new ItemStack(Items.ENDER_PEARL, 3));
        pool.add(new ItemStack(Items.COOKED_BEEF, 12));
        pool.add(new ItemStack(Items.SHIELD, 1));
        pool.add(new ItemStack(Items.WATER_BUCKET, 1));
        pool.add(new ItemStack(Items.TNT, 3));
        Collections.shuffle(pool, RNG);
        int count = 6 + RNG.nextInt(4);
        return new ArrayList<>(pool.subList(0, Math.min(count, pool.size())));
    }

    private static void fillChestAt(ServerLevel level, BlockPos pos, boolean upgradedDrop) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof ChestBlockEntity chest)) return;
        populateContainer(chest, upgradedDrop);
        if (upgradedDrop) {
            FILLED_DROP_CHESTS.add(pos.immutable());
        } else {
            FILLED_HG_CHESTS.add(pos.immutable());
        }
    }

    private static void populateContainer(Container container, boolean upgradedDrop) {
        for (int i = 0; i < container.getContainerSize(); i++) {
            container.setItem(i, ItemStack.EMPTY);
        }
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) slots.add(i);
        Collections.shuffle(slots, RNG);
        List<ItemStack> loot = upgradedDrop ? rollUpgradedDropLoot() : rollClassicHgLoot();
        for (int i = 0; i < loot.size(); i++) {
            container.setItem(slots.get(i), loot.get(i).copy());
        }
        container.setChanged();
    }

    private static int carriersForRound(int round) {
        if (round <= 1) return 1;
        if (round <= 3) return 2;
        if (round <= 5) return 3;
        return Math.min(8, 4 + ((round - 6) / 2));
    }

    private static void startTntRound(ServerLevel level, List<ServerPlayer> players, int round) {
        MinecraftServer server = level.getServer();
        List<ServerPlayer> alive = new ArrayList<>();
        for (ServerPlayer sp : players) {
            if (sp != null && sp.isAlive() && sp.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) {
                alive.add(sp);
            }
        }
        if (alive.size() <= 1) {
            String winner = alive.isEmpty() ? "nadie" : alive.get(0).getName().getString();
            broadcastWinners(server, "TNT TAG", List.of(winner));
            showScreenBanner(server, "§6§lTNT TAG TERMINADO", "§a§lGanador: " + winner);
            foviPlayVictorySound(server);
            tntActive = false;
            tntCarrierTicks.clear();
            tntAlive.clear();
            return;
        }
        tntActive = true;
        tntRound = round;
        tntRoundTicks = FOVI_TNT_ROUND_MAX_SEC * 20;
        lastAnnouncedSec = -1;
        tntCarrierTicks.clear();
        tntAlive.clear();
        for (ServerPlayer sp : alive) tntAlive.add(sp.getUUID());

        int count = Math.min(carriersForRound(round), alive.size());
        Collections.shuffle(alive, RNG);
        List<String> names = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ServerPlayer holder = alive.get(i);
            tntCarrierTicks.put(holder.getUUID(), 15 * 20);
            names.add(holder.getName().getString());
        }
        if (round == 1) { showScreenBanner(server, "§c§lTNT TAG", "§eHa comenzado"); }
        broadcast(server, "§e§lRonda " + round + ": §c§l" + String.join("§f, §c§l", names) + " §r§ftiene la TNT.");
    }

    private static void passTnt(ServerLevel level, ServerPlayer from, ServerPlayer to) {
        long now = System.currentTimeMillis();
        long last = FOVI_TNT_PASS_COOLDOWN_MS.getOrDefault(from.getUUID(), 0L);
        if (now - last < 750L) return;
        FOVI_TNT_PASS_COOLDOWN_MS.put(from.getUUID(), now);
        if (!tntAlive.contains(to.getUUID())) return;
        if (tntCarrierTicks.remove(from.getUUID()) != null) {
            tntCarrierTicks.put(to.getUUID(), 15 * 20);
            broadcast(level.getServer(), "Ronda " + tntRound + ": " + to.getName().getString() + " ahora tiene la TNT.");
        }
    }

    private static void eliminateHolder(MinecraftServer server, UUID uuid) {
        tntCarrierTicks.remove(uuid);
        tntAlive.remove(uuid);
        ServerPlayer victim = server.getPlayerList().getPlayer(uuid);
        String name = victim != null ? victim.getName().getString() : uuid.toString().substring(0, 8);
        if (victim != null) {
            ServerLevel vLevel = victim.level();
            vLevel.playSound(null, victim.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.8f, 1.0f);
            victim.hurtServer(vLevel, vLevel.damageSources().magic(), Float.MAX_VALUE);
            if (victim.isAlive()) {
                victim.kill(vLevel);
            }
            victim.setGameMode(GameType.SPECTATOR);
        }
        broadcast(server, "La ronda " + tntRound + " ha terminado y ha muerto " + name + " por la TNT.");
    }

    private static void tickTntTag(MinecraftServer server, ServerLevel level) {
        if (!tntActive) return;

        Iterator<UUID> it = tntAlive.iterator();
        while (it.hasNext()) {
            UUID id = it.next();
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp == null || sp.gameMode.getGameModeForPlayer() == GameType.SPECTATOR) {
                it.remove();
                tntCarrierTicks.remove(id);
            }
        }

        if (tntAlive.size() <= 1) {
            String winner = "nadie";
            for (UUID id : tntAlive) {
                ServerPlayer sp = server.getPlayerList().getPlayer(id);
                if (sp != null) winner = sp.getName().getString();
            }
            broadcastWinners(server, "TNT TAG", List.of(winner));
            showScreenBanner(server, "§6§lTNT TAG TERMINADO", "§a§lGanador: " + winner);
            foviPlayVictorySound(server);
            tntActive = false;
            tntCarrierTicks.clear();
            tntAlive.clear();
            return;
        }

        if (tntRoundTicks > 0) {
            tntRoundTicks--;
            int sec = (tntRoundTicks + 19) / 20;
            if (sec != lastAnnouncedSec && (sec == 30 || sec == 20 || (sec >= 1 && sec <= 10))) {
                lastAnnouncedSec = sec;
                broadcast(server, "Ronda " + tntRound + ": " + sec + "s");
            }
        }

        List<UUID> expired = new ArrayList<>();
        for (Map.Entry<UUID, Integer> entry : new ArrayList<>(tntCarrierTicks.entrySet())) {
            int next = entry.getValue() - 1;
            if (next <= 0 || tntRoundTicks <= 0) {
                expired.add(entry.getKey());
            } else {
                entry.setValue(next);
            }
        }

        for (UUID id : expired) {
            eliminateHolder(server, id);
        }

        if (tntActive && (tntRoundTicks <= 0 || tntCarrierTicks.isEmpty())) {
            List<ServerPlayer> nextAlive = new ArrayList<>();
            for (UUID id : tntAlive) {
                ServerPlayer sp = server.getPlayerList().getPlayer(id);
                if (sp != null) nextAlive.add(sp);
            }
            startTntRound(level, nextAlive, tntRound + 1);
        }
    }

    private static void applyDisguise(ServerLevel level, ServerPlayer player, BlockState state) {
        clearDisguise(level, player.getUUID());
        hiderDisguises.put(player.getUUID(), state);
        player.setInvisible(true);

        Display.BlockDisplay display = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
        display.setBlockState(state);
        foviMatchBlockVisual(level, display, player.blockPosition());
        BlockPos bp = player.blockPosition();
        BlockPos _snap = player.blockPosition();
        display.setPos(_snap.getX(), _snap.getY(), _snap.getZ());
        display.setYRot(0.0f);
        display.setXRot(0.0f);
        level.addFreshEntity(display);
        disguiseDisplays.put(player.getUUID(), display.getUUID());
    }

    private static void clearDisguise(ServerLevel level, UUID playerId) {
        hiderDisguises.remove(playerId);
        UUID displayId = disguiseDisplays.remove(playerId);
        if (level != null && level.getServer() != null) {
            ServerPlayer _sp = level.getServer().getPlayerList().getPlayer(playerId);
            if (_sp != null) _sp.setInvisible(false);
        }
        if (displayId != null) {
            Entity e = level.getEntity(displayId);
            if (e != null) e.discard();
        }
    }

    private static void syncDisguises(MinecraftServer server) {
        for (Map.Entry<UUID, UUID> entry : new ArrayList<>(disguiseDisplays.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) continue;
            Entity disp = player.level().getEntity(entry.getValue());
            if (disp != null) {
                BlockPos bp = player.blockPosition();
                disp.setPos(bp.getX(), bp.getY(), bp.getZ());
                disp.setYRot(0.0f);
                disp.setXRot(0.0f);
            }
        }
    }

    // === COMMAND BRIDGES FOR ModCommands.java ===
    public static int stopMinigame(CommandSourceStack source, String gameName) {
        tntActive = false;
        tntRound = 0;
        tntCarrierTicks.clear();
        tntAlive.clear();
        ServerLevel level = source.getLevel();
        for (UUID id : new ArrayList<>(disguiseDisplays.keySet())) {
            clearDisguise(level, id);
        }
        broadcast(source.getServer(), gameName + " detenido.");
        return 1;
    }

    public static int startTntTag(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        startTntRound(level, new ArrayList<>(level.players()), 1);
        return 1;
    }

    public static int startHideAndSeek(CommandSourceStack source) {
        ServerPlayer p = source.getPlayer();
        if (p != null) {
            applyDisguise(p.level(), p, Blocks.OAK_LOG.defaultBlockState());
            showScreenBanner(p.level().getServer(), "§a§lESCONDITE", "§eHa comenzado (" + foviFormatDuration(FOVI_HIDE_MAX_TICKS / 20) + ")");
                        p.sendSystemMessage(Component.literal("§6[FoviStudios] §a§lEscondite ha comenzado §r§f(" + foviFormatDuration(FOVI_HIDE_MAX_TICKS / 20) + "). Clic derecho en un bloque para cambiar disfraz."));
        }
        return 1;
    }

    public static int spawnSupplyDrop(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        BlockPos base = BlockPos.containing(source.getPosition());
        BlockPos dropPos = base;
        level.setBlockAndUpdate(dropPos, Blocks.CHEST.defaultBlockState());
        fillChestAt(level, dropPos, true);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, dropPos.getX() + 0.5, dropPos.getY() + 1.0, dropPos.getZ() + 0.5, 25, 0.4, 0.8, 0.4, 0.02);
        level.playSound(null, dropPos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.2f, 1.2f);
        showScreenBanner(source.getServer(), "§b§lSUPPLY DROP", "§fEn X=" + dropPos.getX() + " Y=" + dropPos.getY() + " Z=" + dropPos.getZ());
        broadcast(source.getServer(), "§b§lSupply Drop lanzado §r§fen X=" + dropPos.getX() + " Y=" + dropPos.getY() + " Z=" + dropPos.getZ());
        return 1;
    }

    public static int giveHgChestItem(CommandSourceStack source) {
        ServerPlayer p = source.getPlayer();
        if (p != null) {
            ItemStack chestItem = createChestItem(false);
            p.getInventory().add(chestItem);
            BlockPos targetPos = p.blockPosition().relative(p.getDirection());
            if (p.level().getBlockState(targetPos).isAir()) {
                p.level().setBlockAndUpdate(targetPos, Blocks.CHEST.defaultBlockState());
                fillChestAt(p.level(), targetPos, false);
            }
            p.sendSystemMessage(Component.literal("§6[FoviStudios] §fCofre HG entregado con loot aleatorio de Hunger Games."));
        }
        return 1;
    }


    private static void showScreenBanner(MinecraftServer server, String title, String subtitle) {
        if (server == null) return;
        Component t = Component.literal(title);
        Component s = Component.literal(subtitle);
        ClientboundSetTitlesAnimationPacket anim = new ClientboundSetTitlesAnimationPacket(10, 50, 15);
        ClientboundSetTitleTextPacket tp = new ClientboundSetTitleTextPacket(t);
        ClientboundSetSubtitleTextPacket spkt = new ClientboundSetSubtitleTextPacket(s);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.connection.send(anim);
            sp.connection.send(tp);
            sp.connection.send(spkt);
        }
    }

    private static void broadcastWinners(MinecraftServer server, String gameName, Collection<String> winners) {
        if (server == null) return;
        List<String> clean = new ArrayList<>();
        if (winners != null) {
            for (String w : winners) {
                if (w != null && !w.isBlank()) clean.add(w);
            }
        }
        String joined = clean.isEmpty()
            ? "§7§oSin ganadores"
            : "§a§l✦ " + String.join(" §e§l• §a§l✦ ", clean);

        Component border = Component.literal("§6§m========================================");
        Component header = Component.literal("§6§l🏆 §e§lFIN DE " + gameName.toUpperCase() + " §6§l🏆");
        Component body = Component.literal("§fGanador(es): " + joined);
        Component footer = Component.literal("§6§m========================================");

        FoviStudioServices.recordMatchResult(gameName, clean);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.sendSystemMessage(border);
            sp.sendSystemMessage(header);
            sp.sendSystemMessage(body);
            sp.sendSystemMessage(footer);
        }
    }

    private static List<String> collectActiveWinnerNames(MinecraftServer server, Set<UUID> preferredIds) {
        List<String> names = new ArrayList<>();
        if (server == null) return names;
        if (preferredIds != null && !preferredIds.isEmpty()) {
            for (UUID id : preferredIds) {
                ServerPlayer sp = server.getPlayerList().getPlayer(id);
                if (sp != null && sp.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) {
                    names.add(sp.getName().getString());
                }
            }
        }
        if (names.isEmpty()) {
            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                if (sp.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) {
                    names.add(sp.getName().getString());
                }
            }
        }
        return names;
    }

    private static void restoreAllPlayersVisibility(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.setInvisible(false);
        }
    }


    private static void foviSendActionBar(ServerPlayer player, String text) {
        if (player == null || player.connection == null) return;
        player.connection.send(new ClientboundSetActionBarTextPacket(Component.literal(text)));
    }

    private static void foviApplyLightEnchant(ServerLevel level, ItemStack stack, net.minecraft.resources.ResourceKey<Enchantment> key, int lvl) {
        if (level == null || stack == null || stack.isEmpty()) return;
        level.registryAccess().lookup(Registries.ENCHANTMENT).ifPresent(reg -> {
            reg.get(key).ifPresent(holder -> stack.enchant((Holder<Enchantment>) holder, lvl));
        });
    }

    private static void foviPlayVictorySound(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.level().playSound(null, sp.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9f, 1.1f);
        }
    }

    private static void foviTickQol(MinecraftServer server, ServerLevel overworld) {
        FOVI_QOL_TICK++;

        // TNT Tag: action bar, glowing y pling en cuenta regresiva
        if (false) {
            int sec = (tntRoundTicks + 19) / 20;
            if (FOVI_QOL_TICK % 20 == 0 && sec >= 1 && sec <= 10) {
                for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                    sp.level().playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.8f, 1.6f);
                }
            }
            for (Map.Entry<UUID, Integer> entry : new ArrayList<>(tntCarrierTicks.entrySet())) {
                ServerPlayer holder = server.getPlayerList().getPlayer(entry.getKey());
                if (holder != null) {
                    int remSec = Math.max(0, (entry.getValue() + 19) / 20);
                    holder.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false, false));
                    foviSendActionBar(holder, "§c§l¡TIENES LA TNT! §e" + remSec + "s §7— ¡Golpea a alguien!");
                }
            }
        }

        // Escondite: temporizador de 7 minutos y pulso de Glowing en los últimos 90s
        if (!hiderDisguises.isEmpty()) {
            FOVI_HIDE_TICKS++;
            int remainingSec = Math.max(0, (FOVI_HIDE_MAX_TICKS - FOVI_HIDE_TICKS) / 20);
            FoviStudioServices.updateHideBossBar(server, true, hiderDisguises.size(), remainingSec, Math.max(1, FOVI_HIDE_MAX_TICKS / 20));
            if (remainingSec <= 90 && FOVI_QOL_TICK % (45 * 20) == 0) {
                for (UUID hiderId : new ArrayList<>(hiderDisguises.keySet())) {
                    ServerPlayer sp = server.getPlayerList().getPlayer(hiderId);
                    if (sp != null) {
                        sp.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false, false));
                    }
                }
                broadcast(server, "§e§l[Escondite] §f¡Pulso de radar! Los escondidos brillan 3s.");
            }
            if (remainingSec <= 0) {
                List<String> winners = collectActiveWinnerNames(server, hiderDisguises.keySet());
                for (UUID id : new ArrayList<>(disguiseDisplays.keySet())) {
                    clearDisguise(overworld, id);
                }
                FOVI_HIDE_TICKS = 0;
                restoreAllPlayersVisibility(server);
                showScreenBanner(server, "§6§lESCONDITE TERMINADO", "§a§lTiempo agotado");
                broadcastWinners(server, "ESCONDITE", winners);
                foviPlayVictorySound(server);
            }
        } else {
            FOVI_HIDE_TICKS = 0;
            FoviStudioServices.updateHideBossBar(server, false, 0, 0, 7 * 60);
        }
    }


    private static void foviMatchBlockVisual(ServerLevel level, Display.BlockDisplay display, BlockPos pos) {
        if (level == null || display == null || pos == null) return;
        display.setPos(pos.getX(), pos.getY(), pos.getZ());
        display.setYRot(0.0f);
        display.setXRot(0.0f);
        display.setYHeadRot(0.0f);
        display.setYBodyRot(0.0f);
int blockLight = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos);
        int skyLight = level.getBrightness(net.minecraft.world.level.LightLayer.SKY, pos);
        display.setBrightnessOverride(new Brightness(blockLight, skyLight));
    }


    private static int foviParseDurationSeconds(String raw, int defaultSeconds) {
        if (raw == null || raw.isBlank()) return defaultSeconds;
        String clean = raw.trim().toLowerCase();
        if (clean.matches("^\\d+$")) {
            int val = Integer.parseInt(clean);
            return Math.max(5, Math.min(3600, val));
        }
        Matcher m = Pattern.compile("(\\d+)([ms])").matcher(clean);
        int total = 0;
        boolean matched = false;
        while (m.find()) {
            matched = true;
            int value = Integer.parseInt(m.group(1));
            if ("m".equals(m.group(2))) {
                total += value * 60;
            } else {
                total += value;
            }
        }
        if (!matched || total <= 0) return defaultSeconds;
        return Math.max(5, Math.min(3600, total));
    }

    private static String foviFormatDuration(int totalSeconds) {
        int m = totalSeconds / 60;
        int s = totalSeconds % 60;
        if (m > 0 && s > 0) return m + "m " + s + "s";
        if (m > 0) return m + "m";
        return s + "s";
    
    private static boolean foviIsOp(net.minecraft.commands.CommandSourceStack source, ServerPlayer player) {
        if (player == null || source == null || source.getServer() == null) return false;
        Object list = source.getServer().getPlayerList();
        try {
            Object profile = player.getClass().getMethod("nameAndId").invoke(player);
            for (var m : list.getClass().getMethods()) {
                if (m.getName().equals("isOp") && m.getParameterCount() == 1) {
                    Object res = m.invoke(list, profile);
                    if (res instanceof Boolean b && b) return true;
                }
            }
        } catch (Exception ignored) {}
        try {
            Object ops = list.getClass().getMethod("getOps").invoke(list);
            for (var m : ops.getClass().getMethods()) {
                if (m.getName().equals("get") && m.getParameterCount() == 1) {
                    Object profile = player.getClass().getMethod("nameAndId").invoke(player);
                    if (m.invoke(ops, profile) != null) return true;
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    private static void foviBanUser(net.minecraft.commands.CommandSourceStack source, ServerPlayer target) {
        UserBanList bans = source.getServer().getPlayerList().getBans();
        try {
            Object profile = target.getClass().getMethod("nameAndId").invoke(target);
            var ctor = UserBanListEntry.class.getConstructor(profile.getClass(), Date.class, String.class, Date.class, String.class);
            UserBanListEntry entry = ctor.newInstance(profile, new Date(), "FoviStudios", null, "Baneado por staff");
            bans.add(entry);
        } catch (Exception e) {
            source.getServer().getCommands().performPrefixedCommand(source.withSuppressedOutput(), "ban " + target.getScoreboardName() + " Baneado por staff");
        }
    }

}
