package io.github.hcuadrado428.dopplegangling.mixin.client;

import io.github.hcuadrado428.dopplegangling.client.Minimaps;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Para los minimapas, quien lleva una careta es invisible. */
@Mixin(Entity.class)
abstract class RadarEntityMixin {
    @Inject(method = {"isInvisible", "isInvisibleTo"}, at = @At("HEAD"), cancellable = true)
    private void dopplegangling$invisible(CallbackInfoReturnable<Boolean> cir) {
        if (Minimaps.hides((Entity) (Object) this) && Minimaps.isAsking()) {
            cir.setReturnValue(true);
        }
    }
}
