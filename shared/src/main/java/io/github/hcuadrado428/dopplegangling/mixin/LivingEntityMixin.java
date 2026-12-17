package io.github.hcuadrado428.dopplegangling.mixin;

import io.github.hcuadrado428.dopplegangling.Config;
import io.github.hcuadrado428.dopplegangling.HidingMaskItem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Los mobs ven desde más cerca a quien lleva una careta, como hace el juego con las cabezas de mobs. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "getVisibilityPercent", at = @At("RETURN"), cancellable = true)
    private void dopplegangling$hide(Entity looker, CallbackInfoReturnable<Double> cir) {
        if (HidingMaskItem.hides((Entity) (Object) this)) {
            cir.setReturnValue(cir.getReturnValueD() * Config.get().hidingMaskMobSight);
        }
    }
}
