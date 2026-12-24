package com.fovistudios.minigames.hg;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class HgLootPools {
    private HgLootPools() {}

    public static List<ItemStack> rollChestLoot(RandomSource random, String tier) {
        List<ItemStack> pool = new ArrayList<>();
        pool.add(new ItemStack(Items.STONE_SWORD));
        pool.add(new ItemStack(Items.BOW));
        pool.add(new ItemStack(Items.ARROW, 12 + random.nextInt(13)));
        pool.add(new ItemStack(Items.COOKED_BEEF, 4 + random.nextInt(5)));
        pool.add(new ItemStack(Items.GOLDEN_APPLE, 1));
        pool.add(new ItemStack(Items.SHIELD));
        pool.add(new ItemStack(Items.ENDER_PEARL, 1 + random.nextInt(2)));
        pool.add(new ItemStack(Items.IRON_HELMET));
        pool.add(new ItemStack(Items.IRON_CHESTPLATE));
        pool.add(new ItemStack(Items.TNT, 1 + random.nextInt(2)));

        if ("airdrop_tier3".equalsIgnoreCase(tier) || "tier3".equalsIgnoreCase(tier)) {
            pool.add(new ItemStack(Items.DIAMOND_SWORD));
            pool.add(new ItemStack(Items.DIAMOND_CHESTPLATE));
            pool.add(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE));
        }

        Collections.shuffle(pool);
        int count = Math.min(pool.size(), 4 + random.nextInt(4));
        return pool.subList(0, count);
    }
}
