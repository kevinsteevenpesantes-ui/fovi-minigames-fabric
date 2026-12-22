package com.fovi.minigames.loot;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.LootTable;

public final class HgChestLootFiller {
    private HgChestLootFiller() {}

    public static BlockPos normalizeChestPos(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock) || !state.hasProperty(ChestBlock.TYPE)) return pos;
        ChestType type = state.getValue(ChestBlock.TYPE);
        if (type == ChestType.SINGLE) return pos;
        Direction facing = state.getValue(ChestBlock.FACING);
        BlockPos partner = pos.relative(type == ChestType.LEFT ? facing.getClockWise() : facing.getCounterClockWise());
        return comparePos(pos, partner) <= 0 ? pos : partner;
    }

    private static int comparePos(BlockPos a, BlockPos b) {
        if (a.getX() != b.getX()) return Integer.compare(a.getX(), b.getX());
        if (a.getY() != b.getY()) return Integer.compare(a.getY(), b.getY());
        return Integer.compare(a.getZ(), b.getZ());
    }

    public static void tryFillOnOpen(ServerLevel level, BlockPos clickedPos, ChestBlockEntity chest) {
        BlockPos canonical = normalizeChestPos(level, clickedPos);
        HgChestRegistry.ChestMeta meta = HgChestRegistry.getPlacedChest(canonical);
        if (meta == null) meta = HgChestRegistry.getPlacedChest(clickedPos);
        if (meta == null) return;
        String key = level.dimension().identifier() + ":" + canonical.asLong();
        if (!HgChestRegistry.markOpenedOnce(key)) return;
        LootTable table = HgLootTableResolver.resolve(level, HgLootTableResolver.keyFor(meta.mapId(), meta.tier()));
        if (table == LootTable.EMPTY && !"tier1".equals(meta.tier()) && !"airdrop_tier3".equals(meta.tier())) {
            table = HgLootTableResolver.resolve(level, HgLootTableResolver.keyFor(meta.mapId(), "tier1"));
        }
        chest.setLootTable(HgLootTableResolver.keyFor(meta.mapId(), meta.tier()), level.getRandom().nextLong());
        chest.unpackLootTable(null);
    }
}
