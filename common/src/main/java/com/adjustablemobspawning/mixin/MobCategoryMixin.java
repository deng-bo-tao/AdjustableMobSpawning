package com.adjustablemobspawning.mixin;

import com.adjustablemobspawning.SpawnRules;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobCategory.class)
public abstract class MobCategoryMixin {
    /**
     * Replaces the MONSTER base cap with maxMonstersPerPlayer and scales the
     * ordinary vanilla per-chunk mob cap for every category.
     */
    @Inject(method = "getMaxInstancesPerChunk", at = @At("RETURN"), cancellable = true)
    private void adjustable$scaleMobCap(CallbackInfoReturnable<Integer> cir) {
        int base = cir.getReturnValue();
        MobCategory category = (MobCategory) (Object) this;
        int adjusted = SpawnRules.adjustMobCap(category, base);
        if (adjusted != base) {
            cir.setReturnValue(adjusted);
        }
    }
}
