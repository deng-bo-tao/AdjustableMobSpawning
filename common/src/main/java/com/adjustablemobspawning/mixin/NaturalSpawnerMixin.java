package com.adjustablemobspawning.mixin;

import com.adjustablemobspawning.SpawnRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
    /**
     * Vanilla calls spawnCategoryForChunk once per category. Replace that call
     * with N calls, where N comes from the Rust core and the configured spawn
     * rate: rate 0 disables natural attempts, rate 2 doubles them, 1.5 gives
     * one attempt plus a 50% chance of a second one.
     */
    @Redirect(
            method = "spawnForChunk",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/NaturalSpawner;spawnCategoryForChunk(Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/world/level/NaturalSpawner$SpawnPredicate;Lnet/minecraft/world/level/NaturalSpawner$AfterSpawnCallback;)V"
            )
    )
    private static void adjustable$spawnAttempts(MobCategory category, ServerLevel level, LevelChunk chunk,
                                                 NaturalSpawner.SpawnPredicate predicate,
                                                 NaturalSpawner.AfterSpawnCallback callback) {
        int attempts = SpawnRules.spawnAttempts();
        for (int i = 0; i < attempts; i++) {
            NaturalSpawner.spawnCategoryForChunk(category, level, chunk, predicate, callback);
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
}
