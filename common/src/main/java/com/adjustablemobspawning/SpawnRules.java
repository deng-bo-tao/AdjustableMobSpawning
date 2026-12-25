package com.adjustablemobspawning;

import com.adjustablemobspawning.nativebridge.NativeBridge;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Minecraft-facing glue used by the mixins. Numeric decisions (spawn attempt
 * count, per-spawn count scaling, range test) are delegated to the native
 * core through {@link NativeBridge}; registry lookups and the list snapshot
 * stay here so JNI never has to carry Minecraft objects.
 */
public final class SpawnRules {
    private static SpawnConfig cachedConfig;
    private static Set<String> disabledIds = Set.of();
    private static Map<MobCategory, List<SpawnerData>> extraByCategory = Map.of();

    private static SpawnConfig groupConfig;
    private static final Map<GroupKey, SpawnerData> groupCache = new HashMap<>();
    private static final Set<SpawnerData> scaledInstances = Collections.newSetFromMap(new IdentityHashMap<>());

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
     * the number of players, just like the vanilla cap does.</p>
     */
    public static int adjustMobCap(MobCategory category, int baseCap) {
        SpawnConfig c = SpawnConfig.get();
        if (!c.enabled) {
            return baseCap;
        }
        return category == MobCategory.MONSTER ? c.maxMonstersPerPlayer : baseCap;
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
     * Scales the group size carried by a mob candidate. NaturalSpawner uses
     * SpawnerData.minCount/maxCount as the number of mobs to try to place in
     * this spawn batch.
     */
    public static SpawnerData scaleGroupSize(SpawnerData original) {
        SpawnConfig c = SpawnConfig.get();
        if (!c.enabled || c.spawnCountMultiplier == 1.0) {
            return original;
        }
        return scaleGroupSize0(c, original);
    }

    /** True for SpawnerData objects produced by scaleGroupSize(). */
    public static synchronized boolean isScaledSpawnerData(SpawnerData data) {
        return scaledInstances.contains(data);
    }

    private static synchronized SpawnerData scaleGroupSize0(SpawnConfig c, SpawnerData original) {
        syncGroupCache(c);
        GroupKey key = new GroupKey(original.type, original.getWeight().asInt(), original.minCount, original.maxCount);
        SpawnerData cached = groupCache.get(key);
        if (cached != null) {
            return cached;
        }
        int min;
        int max;
        if (c.spawnCountMultiplier <= 0.0) {
            min = 0;
            max = 0;
        } else {
            min = NativeBridge.scaleSpawnCount(original.minCount, c.spawnCountMultiplier);
            max = NativeBridge.scaleSpawnCount(original.maxCount, c.spawnCountMultiplier);
            min = Math.max(1, min);
            max = Math.max(min, max);
        }
        if (min == original.minCount && max == original.maxCount) {
            return original;
        }
        SpawnerData scaled = new SpawnerData(original.type, original.getWeight(), min, max);
        groupCache.put(key, scaled);
        scaledInstances.add(scaled);
        return scaled;
    }

    /**
     * Scales Mob.getMaxSpawnClusterSize(), the per-call total spawned mob
     * limit checked by NaturalSpawner. The candidate group size is scaled at
     * the same time, otherwise this vanilla cap would stop larger groups at 4
     * for most mobs.
     */
    public static int scaleClusterSize(int base) {
        SpawnConfig c = SpawnConfig.get();
        if (!c.enabled || c.spawnCountMultiplier == 1.0) {
            return base;
        }
        if (c.spawnCountMultiplier <= 0.0 || base <= 0) {
            return 0;
        }
        return Math.max(1, NativeBridge.scaleSpawnCount(base, c.spawnCountMultiplier));
    }

    private static synchronized void syncGroupCache(SpawnConfig c) {
        if (c != groupConfig) {
            groupCache.clear();
            scaledInstances.clear();
            groupConfig = c;
        }
    }

    /**
     * Filters vanilla spawn candidates and appends configured extra mobs.
     * The injected list is used by both the random pick and the later
     * canSpawnMobAt membership check, so custom SpawnerData instances must be
     * stable for a given config snapshot.
     */
    public static WeightedRandomList<SpawnerData> filterMobList(
            WeightedRandomList<SpawnerData> original, MobCategory category) {
        SpawnConfig c = SpawnConfig.get();
        if (!c.enabled) {
            return original;
        }
        ensureCache(c);
        if (disabledIds.isEmpty() && extraByCategory.isEmpty()) {
            return original;
        }

        List<SpawnerData> out = new ArrayList<>();
        boolean changed = false;
        for (SpawnerData data : original.unwrap()) {
            if (isDisabled(data.type)) {
                changed = true;
            } else {
                out.add(data);
            }
        }
        List<SpawnerData> extras = extraByCategory.get(category);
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
        Map<MobCategory, List<SpawnerData>> extras = new EnumMap<>(MobCategory.class);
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
                    .add(new SpawnerData(type, c.extraMobWeight, c.extraMobMinCount, c.extraMobMaxCount));
        }
        disabledIds = disabled;
        extraByCategory = extras;
        cachedConfig = c;
    }

    private record GroupKey(EntityType<?> type, int weight, int min, int max) {
    }
}
