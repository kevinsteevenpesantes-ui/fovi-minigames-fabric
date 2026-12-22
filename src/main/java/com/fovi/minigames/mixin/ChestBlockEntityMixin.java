package com.fovi.minigames.mixin;

import com.fovi.minigames.loot.HgChestLootFiller;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChestBlockEntity.class)
public abstract class ChestBlockEntityMixin {
    @Inject(method = "unpackLootTable", at = @At("HEAD"))
    private void fovi$normalizeDoubleChest(Player player, CallbackInfo ci) {
        ChestBlockEntity self = (ChestBlockEntity) (Object) this;
        if (self.getLevel() instanceof ServerLevel level) {
            HgChestLootFiller.normalizeChestPos(level, self.getBlockPos());
        }
    }
}
