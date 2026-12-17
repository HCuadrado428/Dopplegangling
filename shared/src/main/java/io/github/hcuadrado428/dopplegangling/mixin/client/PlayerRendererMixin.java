package io.github.hcuadrado428.dopplegangling.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.hcuadrado428.dopplegangling.client.ClientDisguises;
import io.github.hcuadrado428.dopplegangling.client.cpm.CpmWarp;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Señala a qué jugador se está dibujando, para deformar su nombre y su modelo de CPM. */
@Mixin(PlayerRenderer.class)
abstract class PlayerRendererMixin {
    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"))
    private void dopplegangling$begin(AbstractClientPlayer player, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        ClientDisguises.beginDrawing(player.getUUID());
        CpmWarp.begin(player, partialTick);
    }

    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("RETURN"))
    private void dopplegangling$end(AbstractClientPlayer player, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        ClientDisguises.endDrawing();
        CpmWarp.end();
    }

    @Inject(method = "scale(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;F)V", at = @At("TAIL"))
    private void dopplegangling$scale(AbstractClientPlayer player, PoseStack pose, float partialTick, CallbackInfo ci) {
        CpmWarp.scale(player, pose);
    }

    @Inject(method = {"renderRightHand", "renderLeftHand"}, at = @At("HEAD"))
    private void dopplegangling$beginHand(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, CallbackInfo ci) {
        CpmWarp.beginHand(player);
    }

    @Inject(method = {"renderRightHand", "renderLeftHand"}, at = @At("RETURN"))
    private void dopplegangling$endHand(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, CallbackInfo ci) {
        CpmWarp.end();
    }
}
