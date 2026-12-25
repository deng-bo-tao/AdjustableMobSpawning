package com.adjustablemobspawning;

import com.adjustablemobspawning.nativebridge.NativeBridge;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.MobSpawnSettings;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Minecraft-facing glue used by the mixins. The numeric decisions (how many
 * spawn attempts, scaled cap, range test) are delegated to the Rust core via
 * {@link NativeBridge}; keeping registry lookups and the list snapshot here
 * avoids crossing JNI with Minecraft objects.
 */
public final class SpawnRules {
    private static SpawnConfig cachedConfig;
    private static Set<String> disabledIds = Set.of();
    private static Map<MobCategory, List<MobSpawnSettings.SpawnerData>> extraByCategory = Map.of();

    private SpawnRules() {
    }

    /** Number of times spawnCategoryForChunk should run for this attempt. */
    public static int spawnAttempts() {
        SpawnConfig c = SpawnConfig.get();
        if (!c.enabled || c.spawnRate == 1.0) {
            return 1;
        }
        return NativeBridge.spawnAttempts(c.spawnRate, ThreadLocalRandom.current().nextDouble());
    }

    /**
     * Returns the (possibly adjusted) MobCategory.getMaxInstancesPerChunk().
     *
     * <p>For MONSTER the base value is replaced by maxMonstersPerPlayer
     * (vanilla 70). SpawnState then computes the level cap as
     * base * spawnableChunkCount / 289; because spawnableChunkCount is derived
     * from the chunks around online players, the total monster cap scales with
     * the number of players, just like the vanilla cap does. The
     * mobCapMultiplier is applied afterwards for all categories.</p>
     */
    public static int adjustMobCap(MobCategory category, int baseCap) {
        SpawnConfig c = SpawnConfig.get();
        if (!c.enabled) {
            return baseCap;
        }
        int base = category == MobCategory.MONSTER ? c.maxMonstersPerPlayer : baseCap;
        if (c.mobCapMultiplier == 1.0) {
            return base;
        }
        return NativeBridge.scaleMobCap(base, c.mobCapMultiplier);
    }

    /** Returns true when a vanilla-close-enough chunk is still within the configured range. */
    public static boolean withinConfiguredRange(double distanceSquared) {
        SpawnConfig c = SpawnConfig.get();
        if (!c.enabled || c.spawnRangeBlocks >= 128) {
            return true;
        }
        return NativeBridge.inRange(distanceSquared, c.spawnRangeBlocks);
    }

    /**
     * Filters vanilla spawn candidates and appends configured extra mobs.
     * The injected list is used by both the random pick and the later
     * canSpawnMobAt membership check, so custom SpawnerData instances must be
     * stable for a given config snapshot.
     */
    public static WeightedRandomList<MobSpawnSettings.SpawnerData> filterMobList(
            WeightedRandomList<MobSpawnSettings.SpawnerData> original, MobCategory category) {
        SpawnConfig c = SpawnConfig.get();
        if (!c.enabled) {
            return original;
        }
        ensureCache(c);
        if (disabledIds.isEmpty() && extraByCategory.isEmpty()) {
            return original;
        }

        List<MobSpawnSettings.SpawnerData> out = new ArrayList<>();
        boolean changed = false;
        for (MobSpawnSettings.SpawnerData data : original.unwrap()) {
            if (isDisabled(data.type)) {
                changed = true;
            } else {
                out.add(data);
            }
        }
        List<MobSpawnSettings.SpawnerData> extras = extraByCategory.get(category);
        if (extras != null && !extras.isEmpty()) {
            out.addAll(extras);
            changed = true;
        }
        if (!changed) {
            return original;
        }
        return WeightedRandomList.create(out);
    }

    private static boolean isDisabled(EntityType<?> type) {
        if (disabledIds.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return id != null && disabledIds.contains(id.toString().toLowerCase(Locale.ROOT));
    }

    private static synchronized void ensureCache(SpawnConfig c) {
        if (c == cachedConfig) {
            return;
        }
        Set<String> disabled = new HashSet<>(c.disabledMobs);
        Map<MobCategory, List<MobSpawnSettings.SpawnerData>> extras = new EnumMap<>(MobCategory.class);
        Set<String> seen = new HashSet<>();
        for (String raw : c.extraMobs) {
            String idText = raw.toLowerCase(Locale.ROOT);
            if (disabled.contains(idText) || !seen.add(idText)) {
                continue;
            }
            ResourceLocation id = ResourceLocation.tryParse(idText);
            if (id == null) {
                continue;
            }
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            if (type == null || type.getCategory() == MobCategory.MISC) {
                continue;
            }
            extras.computeIfAbsent(type.getCategory(), ignored -> new ArrayList<>())
                    .add(new MobSpawnSettings.SpawnerData(type, c.extraMobWeight, c.extraMobMinCount, c.extraMobMaxCount));
        }
        disabledIds = disabled;
        extraByCategory = extras;
        cachedConfig = c;
    }
}
