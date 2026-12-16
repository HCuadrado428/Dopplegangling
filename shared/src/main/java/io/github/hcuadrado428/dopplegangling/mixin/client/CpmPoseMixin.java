package io.github.hcuadrado428.dopplegangling.mixin.client;

import io.github.hcuadrado428.dopplegangling.client.cpm.CpmWarp;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Deforma las piezas de un modelo mientras CPM las coloca. */
@Pseudo
@Mixin(targets = "com.tom.cpm.shared.model.render.ModelRenderManager$RedirectHolder", remap = false)
abstract class CpmPoseMixin {
    @Inject(method = "setupTransform", at = @At("HEAD"), require = 0)
    private void dopplegangling$bend(@Coerce Object stack, @Coerce Object part, boolean before, CallbackInfo ci) {
        if (!before) {
            CpmWarp.transform(stack, part, false);
        }
    }

    @Inject(method = "setupTransform", at = @At("TAIL"), require = 0)
    private void dopplegangling$move(@Coerce Object stack, @Coerce Object part, boolean before, CallbackInfo ci) {
        if (before) {
            CpmWarp.transform(stack, part, true);
        }
    }

    @Inject(method = "copyModel", at = @At("TAIL"), require = 0)
    private void dopplegangling$bendVanilla(Object from, Object to, CallbackInfo ci) {
        CpmWarp.transformVanilla(from, to);
    }
}
