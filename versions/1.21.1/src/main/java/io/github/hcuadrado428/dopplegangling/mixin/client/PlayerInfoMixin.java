package io.github.hcuadrado428.dopplegangling.mixin.client;

import com.mojang.authlib.GameProfile;
import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.client.ClientDisguises;
import io.github.hcuadrado428.dopplegangling.compat.ClientCompat;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** La cara en la lista de jugadores. Nunca se deforma: delataría al impostor. */
@Mixin(PlayerInfo.class)
abstract class PlayerInfoMixin {
    @Shadow
    @Final
    private GameProfile profile;

    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void dopplegangling$skin(CallbackInfoReturnable<PlayerSkin> cir) {
        Owner owner = ClientDisguises.tabOwner(profile.getId());
        if (owner != null) {
            cir.setReturnValue(ClientCompat.skin(owner));
        }
    }
}
