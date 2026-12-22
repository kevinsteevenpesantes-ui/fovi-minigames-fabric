package com.fovi.minigames.item;

import com.fovi.minigames.MinigamesMod;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import java.util.function.UnaryOperator;

public final class ModDataComponents {
    public static final DataComponentType<String> HG_MAP_ID = register(
        "hg_map_id", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8)
    );
    public static final DataComponentType<String> HG_TIER = register(
        "hg_tier", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8)
    );
    private ModDataComponents() {}
    private static <T> DataComponentType<T> register(String name, UnaryOperator<DataComponentType.Builder<T>> op) {
        Identifier id = Identifier.fromNamespaceAndPath(MinigamesMod.MOD_ID, name);
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id, op.apply(DataComponentType.builder()).build());
    }
    public static void init() {}
}
