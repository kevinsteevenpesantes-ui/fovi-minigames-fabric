package com.fovistudios.minigames.command;

import com.fovistudios.minigames.FoviMinigamesMod;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class ModCommands {
    private ModCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("minijuegos")
            .requires(s -> s.getServer() != null)
            .then(Commands.literal("comandos").executes(ctx -> {
                CommandSourceStack src = ctx.getSource();
                src.sendSuccess(() -> Component.literal("§6=== FoviStudios Minigames — Comandos ==="), false);
                src.sendSuccess(() -> Component.literal("§e/tnttag comenzar §7| §c/tnttag detener"), false);
                src.sendSuccess(() -> Component.literal("§e/escondite comenzar §7| §c/escondite detener"), false);
                src.sendSuccess(() -> Component.literal("§e/drop lanzar §7| §c/drop detener"), false);
                src.sendSuccess(() -> Component.literal("§e/hg cofre §7- Cofre HG con loot aleatorio"), false);
                src.sendSuccess(() -> Component.literal("§e/minijuegos comandos §7- Lista de comandos"), false);
                return 1;
            }))
            .then(Commands.literal("detener").executes(ctx ->
                FoviMinigamesMod.stopMinigame(ctx.getSource(), "Minijuegos")
            )));

        dispatcher.register(Commands.literal("tnttag")
            .requires(s -> s.getServer() != null)
            .then(Commands.literal("comenzar").executes(ctx -> FoviMinigamesMod.startTntTag(ctx.getSource())))
            .then(Commands.literal("detener").executes(ctx -> FoviMinigamesMod.stopMinigame(ctx.getSource(), "TNT Tag"))));

        dispatcher.register(Commands.literal("escondite")
            .requires(s -> s.getServer() != null)
            .then(Commands.literal("comenzar").executes(ctx -> FoviMinigamesMod.startHideAndSeek(ctx.getSource())))
            .then(Commands.literal("detener").executes(ctx -> FoviMinigamesMod.stopMinigame(ctx.getSource(), "Escondite"))));

        dispatcher.register(Commands.literal("drop")
            .requires(s -> s.getServer() != null)
            .then(Commands.literal("lanzar").executes(ctx -> FoviMinigamesMod.spawnSupplyDrop(ctx.getSource())))
            .then(Commands.literal("detener").executes(ctx -> FoviMinigamesMod.stopMinigame(ctx.getSource(), "Supply Drop"))));

        dispatcher.register(Commands.literal("hg")
            .requires(s -> s.getServer() != null)
            .then(Commands.literal("cofre").executes(ctx -> FoviMinigamesMod.giveHgChestItem(ctx.getSource()))));
    }
}
