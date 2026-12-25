package com.adjustablemobspawning.mixin;

import com.adjustablemobspawning.SpawnRules;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobMixin {
    /**
     * NaturalSpawner limits one spawn call to mob.getMaxSpawnClusterSize()
     * total mobs (vanilla default 4). Scale this together with the candidate
     * group size so spawnCountMultiplier can actually raise the per-batch count.
     */
    @Inject(method = "getMaxSpawnClusterSize", at = @At("RETURN"), cancellable = true)
    private void adjustable$scaleClusterSize(CallbackInfoReturnable<Integer> cir) {
        int base = cir.getReturnValue();
        int scaled = SpawnRules.scaleClusterSize(base);
        if (scaled != base) {
            cir.setReturnValue(scaled);
        }
    }
}
