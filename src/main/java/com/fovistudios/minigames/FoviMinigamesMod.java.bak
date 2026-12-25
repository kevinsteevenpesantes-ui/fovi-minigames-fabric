package com.fovistudios.minigames;

import com.fovistudios.minigames.command.ModCommands;
import com.fovistudios.minigames.game.GameModeType;
import com.fovistudios.minigames.hg.HgLootPools;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FoviMinigamesMod implements ModInitializer {
    public static final String MOD_ID = "fovi_minigames";
    public static final Logger LOGGER = LoggerFactory.getLogger("FoviStudios");

    private static final int HIDE_AND_SEEK_TICKS = 7 * 60 * 20; // 7 minutos

    private static GameModeType activeMode = GameModeType.LOBBY;
    private static int gameTicksRemaining = 0;
    private static int tntPassCooldownTicks = 0;

    private static UUID tntHolderUuid = null;
    private static UUID tntHeadDisplayUuid = null;

    private static final Set<UUID> hunters = new HashSet<>();
    private static final Set<UUID> hiders = new HashSet<>();
    private static final Map<UUID, BlockState> hiderDisguises = new HashMap<>();
    private static final Map<UUID, UUID> disguiseDisplays = new HashMap<>();

    @Override
    public void onInitialize() {
        LOGGER.info("[FoviStudios] Inicializando FoviMinigames para 26.1.2");

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            ModCommands.register(dispatcher)
        );

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClientSide() || !(world instanceof ServerLevel level)) {
                return InteractionResult.PASS;
            }
            if (!(player instanceof ServerPlayer attacker) || !(entity instanceof ServerPlayer target)) {
                return InteractionResult.PASS;
            }

            if (activeMode == GameModeType.TNT_TAG
                && attacker.getUUID().equals(tntHolderUuid)
                && tntPassCooldownTicks <= 0) {
                setTntHolder(level, target);
                tntPassCooldownTicks = 20;
                broadcast(level, target.getName().getString() + " ahora tiene la TNT!");
                return InteractionResult.SUCCESS;
            }

            if (activeMode == GameModeType.HIDE_AND_SEEK
                && hunters.contains(attacker.getUUID())
                && hiders.contains(target.getUUID())) {
                promoteHiderToHunter(level, target);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClientSide() || !(world instanceof ServerLevel level)) {
                return InteractionResult.PASS;
            }
            if (!(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }

            BlockPos pos = hitResult.getBlockPos();
            BlockState state = level.getBlockState(pos);

            // Cofres HG con loot distinto en cada cofre colocado
            if (state.is(Blocks.CHEST) && hand == InteractionHand.MAIN_HAND) {
                ItemStack held = sp.getItemInHand(hand);
                if (held.is(Items.CHEST)) {
                    populateHgChest(level, pos, "tier1");
                }
            }

            // Escondite: clic derecho en bloque para transformarse en ese bloque
            if (activeMode == GameModeType.HIDE_AND_SEEK && hiders.contains(sp.getUUID())) {
                if (!state.isAir() && !state.is(Blocks.BARRIER)) {
                    applyHiderDisguise(level, sp, state);
                    sp.sendSystemMessage(Component.literal("[FoviStudios] Te disfrazaste de " + state.getBlock().getName().getString() + "."));
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.PASS;
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerLevel level = server.overworld();
            if (activeMode == GameModeType.LOBBY) {
                return;
            }

            if (tntPassCooldownTicks > 0) {
                tntPassCooldownTicks--;
            }

            if (activeMode == GameModeType.TNT_TAG) {
                tickTntTag(level);
            } else if (activeMode == GameModeType.HIDE_AND_SEEK) {
                tickHideAndSeek(level);
            }
        });
    }

    public static int startTntTag(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        stopCurrentGame(level, false);

        List<ServerPlayer> players = new ArrayList<>(level.getServer().getPlayerList().getPlayers());
        if (players.isEmpty()) {
            source.sendFailure(Component.literal("[FoviStudios] No hay jugadores conectados."));
            return 0;
        }

        activeMode = GameModeType.TNT_TAG;
        gameTicksRemaining = 40 * 20;
        tntPassCooldownTicks = 20;

        ServerPlayer holder = players.get(level.getRandom().nextInt(players.size()));
        setTntHolder(level, holder);
        broadcast(level, "TNT Tag iniciado. Portador inicial: " + holder.getName().getString());
        return 1;
    }

    public static int startHideAndSeek(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        stopCurrentGame(level, false);

        List<ServerPlayer> players = new ArrayList<>(level.getServer().getPlayerList().getPlayers());
        if (players.isEmpty()) {
            source.sendFailure(Component.literal("[FoviStudios] No hay jugadores conectados."));
            return 0;
        }

        activeMode = GameModeType.HIDE_AND_SEEK;
        gameTicksRemaining = HIDE_AND_SEEK_TICKS;

        ServerPlayer seeker = players.get(level.getRandom().nextInt(players.size()));
        for (ServerPlayer p : players) {
            if (p.getUUID().equals(seeker.getUUID())) {
                equipHunter(p);
            } else {
                hiders.add(p.getUUID());
                p.removeEffect(MobEffects.GLOWING);
                p.removeEffect(MobEffects.SPEED);
                p.setInvisible(false);
            }
        }
        broadcast(level, "Escondite iniciado (7 min). Cazador: " + seeker.getName().getString());
        return 1;
    }

    public static int giveHgChestItem(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack chest = new ItemStack(Items.CHEST);
        chest.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Cofre HG FoviStudios"));
        player.getInventory().add(chest);
        source.sendSuccess(() -> Component.literal("[FoviStudios] Cofre HG entregado (loot aleatorio por cofre)."), true);
        return 1;
    }

    public static int spawnSupplyDrop(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        BlockPos targetPos = BlockPos.containing(source.getPosition());
        BlockPos spawnPos = targetPos.above(35);

        FallingBlockEntity drop = FallingBlockEntity.fall(level, spawnPos, Blocks.CHEST.defaultBlockState());
        drop.time = 1;
        drop.dropItem = false;

        populateHgChest(level, targetPos, "airdrop_tier3");
        broadcast(level, "Supply Drop lanzado en X=" + targetPos.getX() + " Y=" + targetPos.getY() + " Z=" + targetPos.getZ() + "!");
        return 1;
    }

    public static int stopMinigame(CommandSourceStack source, String label) {
        ServerLevel level = source.getLevel();
        stopCurrentGame(level, true);
        broadcast(level, label + " detenido. Volviendo al lobby de FoviStudios.");
        return 1;
    }

    private static void stopCurrentGame(ServerLevel level, boolean notify) {
        activeMode = GameModeType.LOBBY;
        gameTicksRemaining = 0;
        tntPassCooldownTicks = 0;
        tntHolderUuid = null;
        removeTntHeadDisplay(level);

        for (UUID id : disguiseDisplays.keySet()) {
            Entity e = level.getEntity(id);
            if (e != null) e.discard();
        }
        disguiseDisplays.clear();
        hiderDisguises.clear();
        hunters.clear();
        hiders.clear();

        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.removeEffect(MobEffects.GLOWING);
            p.removeEffect(MobEffects.SPEED);
            p.setInvisible(false);
        }
        if (notify) {
            LOGGER.info("[FoviStudios] Estado de partida limpiado.");
        }
    }

    private static void setTntHolder(ServerLevel level, ServerPlayer holder) {
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.removeEffect(MobEffects.GLOWING);
            p.removeEffect(MobEffects.SPEED);
        }
        tntHolderUuid = holder.getUUID();
        holder.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 600, 0, false, false));
        holder.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 600, 0, false, false));
        syncTntHeadDisplay(level, holder);
    }

    private static void tickTntTag(ServerLevel level) {
        if (tntHolderUuid == null) {
            stopCurrentGame(level, true);
            return;
        }
        ServerPlayer holder = level.getServer().getPlayerList().getPlayer(tntHolderUuid);
        if (holder == null) {
            stopCurrentGame(level, true);
            return;
        }

        holder.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
        holder.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 0, false, false));
        syncTntHeadDisplay(level, holder);

        gameTicksRemaining--;
        if (gameTicksRemaining % 20 == 0) {
            int sec = gameTicksRemaining / 20;
            if (sec == 10 || sec <= 5) {
                broadcast(level, "TNT Tag: " + sec + "s restantes");
            }
        }

        if (gameTicksRemaining <= 0) {
            resolveTntExplosion(level, holder);
        }
    }

    private static void resolveTntExplosion(ServerLevel level, ServerPlayer holder) {
        try {
            level.explode(holder, holder.getX(), holder.getY(), holder.getZ(), 2.0f, Level.ExplosionInteraction.NONE);
        } catch (Throwable t) {
            LOGGER.warn("[FoviStudios] Fallback explosion por conflicto externo: {}", t.getMessage());
        }
        removeTntHeadDisplay(level);
        broadcast(level, holder.getName().getString() + " ha explotado en TNT Tag.");
        stopCurrentGame(level, false);
    }

    private static void equipHunter(ServerPlayer player) {
        hunters.add(player.getUUID());
        hiders.remove(player.getUUID());
        player.setInvisible(false);
        player.addEffect(new MobEffectInstance(MobEffects.GLOWING, HIDE_AND_SEEK_TICKS + 100, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, HIDE_AND_SEEK_TICKS + 100, 0, false, false));
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        if (!player.getInventory().contains(sword)) {
            player.getInventory().add(sword);
        }
    }

    private static void promoteHiderToHunter(ServerLevel level, ServerPlayer target) {
        UUID dispId = disguiseDisplays.remove(target.getUUID());
        Entity disp = dispId != null ? level.getEntity(dispId) : null;
        if (disp != null) disp.discard();
        hiderDisguises.remove(target.getUUID());
        equipHunter(target);
        broadcast(level, target.getName().getString() + " fue encontrado y ahora es cazador!");
    }

    private static void applyHiderDisguise(ServerLevel level, ServerPlayer player, BlockState state) {
        hiderDisguises.put(player.getUUID(), state);
        player.setInvisible(true);

        UUID oldId = disguiseDisplays.remove(player.getUUID());
        Entity old = oldId != null ? level.getEntity(oldId) : null;
        if (old != null) old.discard();

        Display.BlockDisplay display = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
        display.setBlockState(state);
        display.setPos(player.getX(), player.getY(), player.getZ());
        level.addFreshEntity(display);
        disguiseDisplays.put(player.getUUID(), display.getUUID());
    }

    private static void tickHideAndSeek(ServerLevel level) {
        for (Map.Entry<UUID, UUID> entry : new ArrayList<>(disguiseDisplays.entrySet())) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(entry.getKey());
            Entity disp = level.getEntity(entry.getValue());
            if (p == null || !hiders.contains(p.getUUID())) {
                if (disp != null) disp.discard();
                disguiseDisplays.remove(entry.getKey());
                continue;
            }
            if (disp != null) {
                disp.setPos(p.getX() - 0.5, p.getY(), p.getZ() - 0.5);
            }
        }

        if (hiders.isEmpty()) {
            sendTitleToAll(level, "CAZADORES GANAN", "Todos los jugadores fueron encontrados");
            stopCurrentGame(level, false);
            return;
        }

        gameTicksRemaining--;
        if (gameTicksRemaining <= 0) {
            List<String> winners = new ArrayList<>();
            for (UUID id : hiders) {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
                if (p != null) winners.add(p.getName().getString());
            }
            String title = winners.isEmpty() ? "FIN DE RONDA" : "GANADORES: " + String.join(", ", winners);
            sendTitleToAll(level, title, "Sobrevivieron al Escondite de FoviStudios");
            stopCurrentGame(level, false);
        }
    }

    private static void syncTntHeadDisplay(ServerLevel level, ServerPlayer holder) {
        Entity existing = tntHeadDisplayUuid != null ? level.getEntity(tntHeadDisplayUuid) : null;
        Display.BlockDisplay display;
        if (existing instanceof Display.BlockDisplay bd) {
            display = bd;
        } else {
            removeTntHeadDisplay(level);
            display = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
            display.setBlockState(Blocks.TNT.defaultBlockState());
            level.addFreshEntity(display);
            tntHeadDisplayUuid = display.getUUID();
        }
        display.setPos(holder.getX() - 0.5, holder.getY() + holder.getBbHeight() + 0.35, holder.getZ() - 0.5);
    }

    private static void removeTntHeadDisplay(ServerLevel level) {
        if (tntHeadDisplayUuid != null) {
            Entity existing = level.getEntity(tntHeadDisplayUuid);
            if (existing != null) existing.discard();
            tntHeadDisplayUuid = null;
        }
    }

    private static void populateHgChest(ServerLevel level, BlockPos pos, String tier) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ChestBlockEntity chest) {
            chest.clearContent();
            List<ItemStack> loot = HgLootPools.rollChestLoot(level.getRandom(), tier);
            for (int i = 0; i < loot.size(); i++) {
                chest.setItem(i * 3, loot.get(i));
            }
            chest.setChanged();
        }
    }

    private static void sendTitleToAll(ServerLevel level, String title, String subtitle) {
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(subtitle)));
        }
        broadcast(level, title + " — " + subtitle);
    }

    private static void broadcast(ServerLevel level, String message) {
        Component text = Component.literal("[FoviMinigames] " + message);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            player.sendSystemMessage(text);
        }
        LOGGER.info(message);
    }
}
