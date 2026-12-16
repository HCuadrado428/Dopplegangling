package io.github.hcuadrado428.dopplegangling.mixin.client;

import io.github.hcuadrado428.dopplegangling.HidingMaskItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Quien lleva una careta no enseña el nombre, salvo a su pareja de dúo. */
@Mixin(LivingEntityRenderer.class)
abstract class HiddenNameMixin {
    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void dopplegangling$hideName(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (HidingMaskItem.hides(entity, Minecraft.getInstance().player)) {
            cir.setReturnValue(false);
        }
    }
}
