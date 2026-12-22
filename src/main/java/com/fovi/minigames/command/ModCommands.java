package com.fovi.minigames.command;

import com.fovi.minigames.event.EventManager;
import com.fovi.minigames.item.ModDataComponents;
import com.fovi.minigames.item.ModItems;
import com.fovi.minigames.loot.HgChestRegistry;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.Locale;

public final class ModCommands {
    private static final SuggestionProvider<CommandSourceStack> MAP_SUGGESTIONS =
        (ctx, b) -> SharedSuggestionProvider.suggest(HgChestRegistry.getKnownMaps(), b);
    private static final SuggestionProvider<CommandSourceStack> TIER_SUGGESTIONS =
        (ctx, b) -> SharedSuggestionProvider.suggest(HgChestRegistry.getKnownTiers(), b);
    private ModCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) -> {
            dispatcher.register(Commands.literal("minijuego").requires(s -> s.getServer() != null)
                .then(Commands.literal("dar_cofre")
                    .then(Commands.argument("mapa", StringArgumentType.word()).suggests(MAP_SUGGESTIONS)
                        .then(Commands.argument("tier", StringArgumentType.word()).suggests(TIER_SUGGESTIONS)
                            .executes(ctx -> {
                                ServerPlayer p = ctx.getSource().getPlayerOrException();
                                String map = sanitize(StringArgumentType.getString(ctx, "mapa"), "map_default");
                                String tier = sanitize(StringArgumentType.getString(ctx, "tier"), "tier1");
                                HgChestRegistry.registerKnownMap(map);
                                HgChestRegistry.registerKnownTier(tier);
                                ItemStack stack = new ItemStack(ModItems.HG_CHEST);
                                stack.set(ModDataComponents.HG_MAP_ID, map);
                                stack.set(ModDataComponents.HG_TIER, tier);
                                p.getInventory().add(stack);
                                ctx.getSource().sendSuccess(() -> Component.literal("Cofre HG: " + map + " (" + tier + ")"), true);
                                return 1;
                            })))));
            dispatcher.register(Commands.literal("tnttag").requires(s -> s.getServer() != null)
                .then(Commands.literal("comenzar").executes(ctx -> {
                    EventManager.startTntTag(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.literal("TNT Tag iniciado."), true);
                    return 1;
                })));
            dispatcher.register(Commands.literal("escondite").requires(s -> s.getServer() != null)
                .then(Commands.literal("comenzar").executes(ctx -> {
                    EventManager.startPropHunt(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.literal("Prop Hunt iniciado."), true);
                    return 1;
                })));
            dispatcher.register(Commands.literal("drop").requires(s -> s.getServer() != null)
                .then(Commands.literal("lanzar").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    ItemStack drop = new ItemStack(ModItems.HG_CHEST);
                    drop.set(ModDataComponents.HG_MAP_ID, "airdrop");
                    drop.set(ModDataComponents.HG_TIER, "airdrop_tier3");
                    p.getInventory().add(drop);
                    ctx.getSource().sendSuccess(() -> Component.literal("Airdrop tier3 entregado."), true);
                    return 1;
                })).then(Commands.literal("detener").executes(ctx -> { ctx.getSource().sendSuccess(() -> Component.literal("Drop detenido."), true); return 1; })));
        });
    }

    private static String sanitize(String in, String fb) {
        return (in == null || in.isBlank()) ? fb : in.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_\\-]", "_");
    }
}
