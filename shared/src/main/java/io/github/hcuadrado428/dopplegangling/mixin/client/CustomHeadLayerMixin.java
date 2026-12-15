package io.github.hcuadrado428.dopplegangling.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.hcuadrado428.dopplegangling.Dopplegangling;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La máscara puesta no se dibuja: delataría al impostor. */
@Mixin(CustomHeadLayer.class)
abstract class CustomHeadLayerMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At("HEAD"), cancellable = true)
    private void dopplegangling$hideMask(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity, float limbSwing, float limbSwingAmount,
                                          float partialTick, float age, float headYaw, float headPitch, CallbackInfo ci) {
        if (entity.getItemBySlot(EquipmentSlot.HEAD).is(Dopplegangling.MASK)) {
            ci.cancel();
        }
    }
}
