package com.fovi.minigames.event;

import net.minecraft.server.MinecraftServer;

public final class EventManager {
    public enum Mode { NONE, TNT_TAG, HUNGER_GAMES, PROP_HUNT }
    private static Mode activeMode = Mode.NONE;
    private static int tntTickCounter = 0;
    private EventManager() {}
    public static Mode getActiveMode() { return activeMode; }
    public static void startTntTag(MinecraftServer s) { activeMode = Mode.TNT_TAG; tntTickCounter = 0; }
    public static void startPropHunt(MinecraftServer s) { activeMode = Mode.PROP_HUNT; }
    public static void startHungerGames(MinecraftServer s) { activeMode = Mode.HUNGER_GAMES; }
    public static void onServerTick(MinecraftServer s) { if (activeMode == Mode.TNT_TAG) tntTickCounter++; }
}
