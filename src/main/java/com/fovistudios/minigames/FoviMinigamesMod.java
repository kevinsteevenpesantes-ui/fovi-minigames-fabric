package com.fovistudios.minigames;





import net.minecraft.world.level.Level;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Display;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class FoviMinigamesMod implements ModInitializer {
    public static final String MOD_ID = "fovi_minigames";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private enum GameModeState {
        LOBBY,
        TNT_TAG,
        HIDE_AND_SEEK
    }

    private GameModeState state = GameModeState.LOBBY;
    private int tntTagTicksRemaining = 0;
    private UUID tntHolderUuid = null;
    private final Set<UUID> hunters = new HashSet<>();

    @Override
    public void onInitialize() {
        LOGGER.info("Inicializando FoviStudios Minigames para 26.1.2");

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                registerCommands(dispatcher));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (state == GameModeState.TNT_TAG && tntTagTicksRemaining > 0) {
                tntTagTicksRemaining--;
                if (tntTagTicksRemaining % 20 == 0) {
                    int seconds = tntTagTicksRemaining / 20;
                    if (seconds == 10 || seconds == 5 || seconds <= 3) {
                        broadcast(server.overworld(), "TNT Tag: " + seconds + "s restantes");
                    }
                }
                if (tntTagTicksRemaining == 0) {
                    resolveTntExplosion(server.overworld());
                }
            } else if (state == GameModeState.HIDE_AND_SEEK) {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    if (hunters.contains(player.getUUID())) {
                        player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
                    }
                }
            }
        });
    }

    private void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("minijuego")
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(
                            () -> Component.literal("Estado actual: " + state.name()), false);
                    return 1;
                })
                .then(Commands.literal("lobby").executes(ctx -> {
                    state = GameModeState.LOBBY;
                    tntTagTicksRemaining = 0;
                    tntHolderUuid = null;
                    hunters.clear();
                    broadcast(ctx.getSource().getLevel(), "Volviendo al lobby de FoviStudios.");
                    return 1;
                })));

        dispatcher.register(Commands.literal("tnttag")
                .then(Commands.literal("comenzar").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    var players = level.players();
                    if (players.isEmpty()) {
                        ctx.getSource().sendFailure(Component.literal("No hay jugadores en el mundo."));
                        return 0;
                    }
                    state = GameModeState.TNT_TAG;
                    tntTagTicksRemaining = 20 * 30;
                    ServerPlayer holder = players.get(level.getRandom().nextInt(players.size()));
                    tntHolderUuid = holder.getUUID();
                    holder.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 30, 1, false, false));
                    broadcast(level, "TNT Tag iniciado. Tiene la TNT: " + holder.getName().getString());
                    return 1;
                })));

        dispatcher.register(Commands.literal("escondite")
                .then(Commands.literal("comenzar").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    var players = level.players();
                    if (players.isEmpty()) {
                        ctx.getSource().sendFailure(Component.literal("No hay jugadores en el mundo."));
                        return 0;
                    }
                    state = GameModeState.HIDE_AND_SEEK;
                    hunters.clear();
                    ServerPlayer hunter = players.get(level.getRandom().nextInt(players.size()));
                    hunters.add(hunter.getUUID());
                    broadcast(level, "Escondite iniciado. Cazador: " + hunter.getName().getString());
                    return 1;
                })));

        dispatcher.register(Commands.literal("drop")
                .then(Commands.literal("lanzar").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    BlockPos base = BlockPos.containing(ctx.getSource().getPosition()).above(25);
                    FallingBlockEntity crate = FallingBlockEntity.fall(level, base, Blocks.CHEST.defaultBlockState());
                    if (crate != null) {
                        crate.dropItem = true;
                        level.addFreshEntity(crate);
                    }
                    broadcast(level, "Supply drop lanzado en X=" + base.getX() + " Z=" + base.getZ());
                    return 1;
                })));
    }

    private void resolveTntExplosion(ServerLevel level) {
        ServerPlayer holder = (tntHolderUuid != null && level.getServer() != null)
            ? level.getServer().getPlayerList().getPlayer(tntHolderUuid)
            : null;
        try {
            if (holder != null) {
                level.explode(holder, holder.getX(), holder.getY(), holder.getZ(), 2.0f, Level.ExplosionInteraction.NONE);
            }
        } catch (Throwable t) {
            System.err.println("[FoviMinigames] Fallback explosion por conflicto externo: " + t.getMessage());
        }
        removeTntHeadEntity(level);
        if (holder != null) {
            broadcast(level, holder.getName().getString() + " ha explotado en TNT Tag.");
        }

        state = GameModeState.LOBBY;
        tntHolderUuid = null;
    }

    private void broadcast(ServerLevel level, String message) {
        Component text = Component.literal("[FoviMinigames] " + message);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            player.sendSystemMessage(text);
        }
        LOGGER.info(message);
    }

    private static UUID activeTntEntityUuid = null;

    private static void syncTntHeadEntity(net.minecraft.server.level.ServerLevel level, net.minecraft.server.level.ServerPlayer holder) {
        removeTntHeadEntity(level);
        if (level == null || holder == null) return;
        Display.BlockDisplay display = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
        display.setBlockState(Blocks.TNT.defaultBlockState());
        display.setPos(holder.getX(), holder.getY() + holder.getBbHeight() + 0.35, holder.getZ());
        level.addFreshEntity(display);
        activeTntEntityUuid = display.getUUID();
        System.out.println("[FoviMinigames] TNT cabeza spawn uuid=" + activeTntEntityUuid);
    }

    private static void updateTntHeadPosition(net.minecraft.server.level.ServerLevel level, net.minecraft.server.level.ServerPlayer holder) {
        if (level == null || holder == null) return;
        if (activeTntEntityUuid == null) {
            syncTntHeadEntity(level, holder);
            return;
        }
        Entity entity = level.getEntity(activeTntEntityUuid);
        if (entity == null) {
            syncTntHeadEntity(level, holder);
            return;
        }
        entity.setPos(holder.getX(), holder.getY() + holder.getBbHeight() + 0.35, holder.getZ());
    }

    private static void removeTntHeadEntity(net.minecraft.server.level.ServerLevel level) {
        if (level == null || activeTntEntityUuid == null) return;
        Entity entity = level.getEntity(activeTntEntityUuid);
        if (entity != null) {
            entity.discard();
        }
        activeTntEntityUuid = null;
    }

}
