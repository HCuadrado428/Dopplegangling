package io.github.hcuadrado428.dopplegangling.mixin.client;

import com.mojang.authlib.GameProfile;
import io.github.hcuadrado428.dopplegangling.client.cpm.CpmClient;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Solo se aplica si está instalado Customizable Player Models. */
@Pseudo
@Mixin(targets = "com.tom.cpm.client.PlayerProfile", remap = false)
abstract class CpmProfileMixin {
    @Inject(method = "getPlayerProfile", at = @At("HEAD"), cancellable = true, require = 0)
    private static void dopplegangling$disguise(Player player, CallbackInfoReturnable<GameProfile> cir) {
        GameProfile profile = player == null ? null : CpmClient.profileFor(player.getUUID());
        if (profile != null) {
            cir.setReturnValue(profile);
        }
    }
}
