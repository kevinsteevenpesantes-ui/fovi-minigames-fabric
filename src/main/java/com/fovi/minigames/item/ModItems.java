package com.fovi.minigames.item;

import com.fovi.minigames.MinigamesMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;

public final class ModItems {
    public static final Item HG_CHEST = Registry.register(
        BuiltInRegistries.ITEM,
        Identifier.fromNamespaceAndPath(MinigamesMod.MOD_ID, "hg_chest"),
        new HgChestItem(Blocks.CHEST, new Item.Properties())
    );
    private ModItems() {}
    public static void init() {}
}
