package io.github.hcuadrado428.dopplegangling.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.hcuadrado428.dopplegangling.client.ClientDisguises;
import io.github.hcuadrado428.dopplegangling.client.ModelWarp;
import io.github.hcuadrado428.dopplegangling.client.cpm.CpmWarp;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
    @Unique
    private ModelPart[] dopplegangling$warped;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void dopplegangling$warp(LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, CallbackInfo ci) {
        float distortion = entity instanceof Player && !CpmWarp.replaces(entity.getUUID()) ? ClientDisguises.bend(entity.getUUID(), Mth.frac(age)) : 0;
        if (dopplegangling$warped != null) {
            ModelWarp.reset(dopplegangling$warped);
            dopplegangling$warped = null;
        }
        if (distortion > 1) {
            PlayerModel<?> model = (PlayerModel<?>) (Object) this;
            dopplegangling$warped = ModelWarp.parts(model);
            ModelWarp.apply(model, distortion);
        }
    }

    @Inject(method = "translateToHand", at = @At("TAIL"))
    private void dopplegangling$hold(HumanoidArm arm, PoseStack pose, CallbackInfo ci) {
        CpmWarp.hold(arm, pose);
    }
}
