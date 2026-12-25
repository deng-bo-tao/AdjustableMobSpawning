package com.adjustablemobspawning.mixin;

import com.adjustablemobspawning.SpawnRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
    /**
     * Vanilla's spawnCategoryForChunk calls spawnCategoryForPosition once.
     * Replace that inner call with N calls, where N comes from the configured
     * spawn rate: rate 0 disables natural attempts, rate 2 doubles them, 1.5
     * gives one attempt plus a 50% chance of a second one.
     *
     * <p>The redirect deliberately targets the call inside
     * spawnCategoryForChunk rather than the spawnCategoryForChunk call in
     * spawnForChunk. Mods such as Carpet redirect the latter call to implement
     * their own spawn-tries multiplier; conflicting redirectors on the same
     * call site make Mixin skip one of them. Nested inside the chunk method,
     * our multiplier composes with Carpet's spawn tries instead of fighting
     * over the same injection point.</p>
     */
    @Redirect(
            method = "spawnCategoryForChunk",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/NaturalSpawner;spawnCategoryForPosition(Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/NaturalSpawner$SpawnPredicate;Lnet/minecraft/world/level/NaturalSpawner$AfterSpawnCallback;)V"
            ),
            require = 0
    )
    private static void adjustable$spawnAttempts(MobCategory category, ServerLevel level, ChunkAccess chunk, BlockPos pos,
                                                 NaturalSpawner.SpawnPredicate predicate,
                                                 NaturalSpawner.AfterSpawnCallback callback) {
        int attempts = SpawnRules.spawnAttempts();
        for (int i = 0; i < attempts; i++) {
            NaturalSpawner.spawnCategoryForPosition(category, level, chunk, pos, predicate, callback);
        }
    }

    /**
     * Every random mob pick and the later canSpawnMobAt check go through
     * mobsAt. Filtering here removes disabled entity types and appends the
     * user-configured "extra mobs" with their weight/min/max group size.
     */
    @Inject(method = "mobsAt", at = @At("RETURN"), cancellable = true)
    private static void adjustable$filterMobList(ServerLevel level, StructureManager structureManager,
                                                 ChunkGenerator generator, MobCategory category, BlockPos pos,
                                                 Holder<Biome> holder,
                                                 CallbackInfoReturnable<WeightedRandomList<MobSpawnSettings.SpawnerData>> cir) {
        WeightedRandomList<MobSpawnSettings.SpawnerData> result = cir.getReturnValue();
        if (result == null) {
            return;
        }
        WeightedRandomList<MobSpawnSettings.SpawnerData> filtered = SpawnRules.filterMobList(result, category);
        if (filtered != result) {
            cir.setReturnValue(filtered);
        }
    }

    /**
     * NaturalSpawner takes SpawnerData.minCount/maxCount as the group size for
     * this spawn batch. Wrap the selected candidate with the scaled group size
     * (the original list stays untouched for biome membership checks).
     */
    @Inject(method = "getRandomSpawnMobAt", at = @At("RETURN"), cancellable = true)
    private static void adjustable$scaleGroupSize(ServerLevel level, StructureManager structureManager,
                                                  ChunkGenerator generator, MobCategory category,
                                                  RandomSource random, BlockPos pos,
                                                  CallbackInfoReturnable<Optional<MobSpawnSettings.SpawnerData>> cir) {
        Optional<MobSpawnSettings.SpawnerData> current = cir.getReturnValue();
        if (current == null || current.isEmpty()) {
            return;
        }
        MobSpawnSettings.SpawnerData original = current.get();
        MobSpawnSettings.SpawnerData scaled = SpawnRules.scaleGroupSize(original);
        if (scaled != original) {
            cir.setReturnValue(Optional.of(scaled));
        }
    }

    /**
     * A scaled candidate is a copy and is not equal (by identity) to the
     * original entry in the biome's spawn list, so the vanilla contains()
     * check in canSpawnMobAt would reject it. The candidate was chosen from
     * that very list by getRandomSpawnMobAt, so accept our scaled copies here;
     * the remaining placement/rule checks still run in
     * isValidSpawnPostitionForType.
     */
    @Inject(method = "canSpawnMobAt", at = @At("HEAD"), cancellable = true)
    private static void adjustable$allowScaledCandidate(ServerLevel level, StructureManager structureManager,
                                                        ChunkGenerator generator, MobCategory category,
                                                        MobSpawnSettings.SpawnerData spawnerData, BlockPos pos,
                                                        CallbackInfoReturnable<Boolean> cir) {
        if (SpawnRules.isScaledSpawnerData(spawnerData)) {
            cir.setReturnValue(true);
        }
    }
}
