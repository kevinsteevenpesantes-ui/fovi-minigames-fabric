package com.fovi.minigames;

import com.fovi.minigames.command.ModCommands;
import com.fovi.minigames.event.EventManager;
import com.fovi.minigames.item.ModDataComponents;
import com.fovi.minigames.item.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MinigamesMod implements ModInitializer {
    public static final String MOD_ID = "minigames";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModDataComponents.init();
        ModItems.init();
        ModCommands.register();
        ServerTickEvents.END_SERVER_TICK.register(EventManager::onServerTick);
        LOGGER.info("FoviStudios Minigames inicializado.");
    }
}
