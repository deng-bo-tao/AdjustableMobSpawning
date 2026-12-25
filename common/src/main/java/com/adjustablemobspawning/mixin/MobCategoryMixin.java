package com.adjustablemobspawning.mixin;

import com.adjustablemobspawning.SpawnConfig;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MobCategory.class, priority = 2000)
public abstract class MobCategoryMixin {
    /**
     * For MONSTER, return maxMonstersPerPlayer as the base per-player mob cap.
     *
     * <p>This runs at HEAD with a high priority so it also works when Carpet's
     * MobCategory mixin is present. Carpet replaces the return value at HEAD
     * as well (using its mobcap exponent); if that ran first, a RETURN
     * injection here would never be reached. For non-monster categories this
     * handler does nothing, so Carpet's own mobcap rules still apply there.</p>
     */
    @Inject(method = "getMaxInstancesPerChunk", at = @At("HEAD"), cancellable = true)
    private void adjustable$applyMaxMonsters(CallbackInfoReturnable<Integer> cir) {
        MobCategory category = (MobCategory) (Object) this;
        if (category == MobCategory.MONSTER) {
            SpawnConfig cfg = SpawnConfig.get();
            if (cfg.enabled) {
                cir.setReturnValue(cfg.maxMonstersPerPlayer);
            }
        }
    }
}
