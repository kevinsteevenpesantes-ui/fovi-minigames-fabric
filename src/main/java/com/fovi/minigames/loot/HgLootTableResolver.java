package com.fovi.minigames.loot;

import com.fovi.minigames.MinigamesMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.loot.LootTable;

public final class HgLootTableResolver {
    private HgLootTableResolver() {}
    public static ResourceKey<LootTable> keyFor(String mapId, String tier) {
        String path = "airdrop_tier3".equals(tier) ? "hg/airdrop_tier3" : "hg/" + mapId + "_" + tier;
        return ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(MinigamesMod.MOD_ID, path));
    }
    public static LootTable resolve(ServerLevel level, ResourceKey<LootTable> key) {
        MinecraftServer server = level.getServer();
        return server == null ? LootTable.EMPTY : server.reloadableRegistries().getLootTable(key);
    }
}
