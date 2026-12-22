package com.fovi.minigames.item;

import com.fovi.minigames.MinigamesMod;
import com.fovi.minigames.loot.HgChestRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import java.util.Locale;

public class HgChestItem extends BlockItem {
    public HgChestItem(Block block, Properties properties) { super(block, properties); }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        InteractionResult result = super.place(context);
        if (result.consumesAction()) {
            Level level = context.getLevel();
            if (!level.isClientSide()) {
                BlockPos pos = context.getClickedPos();
                String mapId = sanitize(context.getItemInHand().getOrDefault(ModDataComponents.HG_MAP_ID, "map_default"), "map_default");
                String tier = sanitize(context.getItemInHand().getOrDefault(ModDataComponents.HG_TIER, "tier1"), "tier1");
                HgChestRegistry.registerKnownMap(mapId);
                HgChestRegistry.registerKnownTier(tier);
                HgChestRegistry.registerPlacedChest(pos, mapId, tier);
                String lootPath = "airdrop_tier3".equals(tier)
                    ? MinigamesMod.MOD_ID + ":hg/airdrop_tier3"
                    : MinigamesMod.MOD_ID + ":hg/" + mapId + "_" + tier;
                if (context.getPlayer() instanceof ServerPlayer player) {
                    player.sendSystemMessage(Component.literal(
                        "§6[FoviStudios · HG] §aCofre colocado en §f" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ()
                            + " §7| Mapa: §f" + mapId + " §7| Tier: §e" + tier + " §7| Loot: §b" + lootPath
                    ));
                }
            }
        }
        return result;
    }

    private static String sanitize(String input, String fallback) {
        if (input == null || input.isBlank()) return fallback;
        return input.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_\\-]", "_");
    }
}
