package io.github.hcuadrado428.dopplegangling.mixin;

import io.github.hcuadrado428.dopplegangling.Disguises;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ChatMixin {
    @Inject(method = "broadcastChatMessage", at = @At("HEAD"))
    private void dopplegangling$begin(PlayerChatMessage message, CallbackInfo ci) {
        Disguises.beginChat();
    }

    @Inject(method = "broadcastChatMessage", at = @At("RETURN"))
    private void dopplegangling$end(PlayerChatMessage message, CallbackInfo ci) {
        Disguises.endChat();
    }
}
