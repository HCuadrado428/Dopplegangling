package io.github.hcuadrado428.dopplegangling.mixin.client;

import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.client.ClientDisguises;
import io.github.hcuadrado428.dopplegangling.client.MonsterTextures;
import io.github.hcuadrado428.dopplegangling.compat.ClientCompat;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void dopplegangling$skin(CallbackInfoReturnable<PlayerSkin> cir) {
        UUID id = ((AbstractClientPlayer) (Object) this).getUUID();
        Owner owner = ClientDisguises.owner(id);
        if (owner == null) {
            return;
        }
        PlayerSkin skin = ClientCompat.skin(owner);
        ResourceLocation texture = MonsterTextures.of(id, skin.texture(), skin.model() == PlayerSkin.Model.SLIM);
        cir.setReturnValue(texture == skin.texture() ? skin
                : new PlayerSkin(texture, null, skin.capeTexture(), skin.elytraTexture(), skin.model(), skin.secure()));
    }
}
