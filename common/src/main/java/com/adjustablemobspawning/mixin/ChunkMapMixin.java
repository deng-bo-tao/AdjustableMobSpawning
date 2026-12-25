package com.adjustablemobspawning.mixin;

import com.adjustablemobspawning.SpawnConfig;
import com.adjustablemobspawning.SpawnRules;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {
    /**
     * Vanilla uses a fixed 128-block radius when deciding whether a chunk is
     * close enough to a player for natural spawning. When the configured range
     * is smaller, turn true results beyond that range into false.
     */
    @Inject(method = "playerIsCloseEnoughForSpawning", at = @At("RETURN"), cancellable = true)
    private void adjustable$limitSpawnRange(ServerPlayer player, ChunkPos chunkPos,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue()) {
            return;
        }
        SpawnConfig cfg = SpawnConfig.get();
        if (!cfg.enabled || cfg.spawnRangeBlocks >= 128) {
            return;
        }
        double dx = (double) (chunkPos.x * 16 + 8) - player.getX();
        double dz = (double) (chunkPos.z * 16 + 8) - player.getZ();
        if (!SpawnRules.withinConfiguredRange(dx * dx + dz * dz)) {
            cir.setReturnValue(false);
        }
    }
}
