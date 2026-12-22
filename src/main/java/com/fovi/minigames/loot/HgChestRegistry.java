package com.fovi.minigames.loot;

import net.minecraft.core.BlockPos;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class HgChestRegistry {
    public static final List<String> DEFAULT_MAPS = List.of("map_default", "arena_norte", "arena_sur", "centro_hg");
    public static final List<String> DEFAULT_TIERS = List.of("tier1", "tier2", "airdrop_tier3");
    private static final Set<String> KNOWN_MAPS = Collections.synchronizedSet(new LinkedHashSet<>(DEFAULT_MAPS));
    private static final Set<String> KNOWN_TIERS = Collections.synchronizedSet(new LinkedHashSet<>(DEFAULT_TIERS));
    private static final Map<Long, ChestMeta> PLACED_CHESTS = new ConcurrentHashMap<>();
    private static final Set<String> OPENED_CHEST_KEYS = Collections.synchronizedSet(new LinkedHashSet<>());
    public record ChestMeta(String mapId, String tier) {}
    private HgChestRegistry() {}
    public static void registerKnownMap(String m) { if (m != null && !m.isBlank()) KNOWN_MAPS.add(m.trim().toLowerCase()); }
    public static void registerKnownTier(String t) { if (t != null && !t.isBlank()) KNOWN_TIERS.add(t.trim().toLowerCase()); }
    public static Set<String> getKnownMaps() { return Set.copyOf(KNOWN_MAPS); }
    public static Set<String> getKnownTiers() { return Set.copyOf(KNOWN_TIERS); }
    public static void registerPlacedChest(BlockPos pos, String mapId, String tier) { PLACED_CHESTS.put(pos.asLong(), new ChestMeta(mapId, tier)); }
    public static ChestMeta getPlacedChest(BlockPos pos) { return PLACED_CHESTS.get(pos.asLong()); }
    public static boolean markOpenedOnce(String key) { return OPENED_CHEST_KEYS.add(key); }
    public static void clear() {
        PLACED_CHESTS.clear();
        OPENED_CHEST_KEYS.clear();
        KNOWN_MAPS.addAll(DEFAULT_MAPS);
        KNOWN_TIERS.addAll(DEFAULT_TIERS);
    }
}
