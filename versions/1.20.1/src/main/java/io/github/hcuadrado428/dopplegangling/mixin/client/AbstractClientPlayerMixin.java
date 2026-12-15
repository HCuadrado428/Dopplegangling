package io.github.hcuadrado428.dopplegangling.mixin.client;

import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.client.ClientDisguises;
import io.github.hcuadrado428.dopplegangling.client.MonsterTextures;
import io.github.hcuadrado428.dopplegangling.compat.ClientCompat;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
    @Unique
    private UUID dopplegangling$id() {
        return ((AbstractClientPlayer) (Object) this).getUUID();
    }

    @Unique
    private ClientCompat.Skin dopplegangling$disguise() {
        Owner owner = ClientDisguises.owner(dopplegangling$id());
        return owner == null ? null : ClientCompat.skin(owner);
    }

    @Inject(method = "getSkinTextureLocation", at = @At("HEAD"), cancellable = true)
    private void dopplegangling$skin(CallbackInfoReturnable<ResourceLocation> cir) {
        ClientCompat.Skin skin = dopplegangling$disguise();
        if (skin != null) {
            cir.setReturnValue(MonsterTextures.of(dopplegangling$id(), skin.texture, "slim".equals(skin.model)));
        }
    }

    @Inject(method = "getModelName", at = @At("HEAD"), cancellable = true)
    private void dopplegangling$model(CallbackInfoReturnable<String> cir) {
        ClientCompat.Skin skin = dopplegangling$disguise();
        if (skin != null) {
            cir.setReturnValue(skin.model);
        }
    }

    @Inject(method = "getCloakTextureLocation", at = @At("HEAD"), cancellable = true)
    private void dopplegangling$cape(CallbackInfoReturnable<ResourceLocation> cir) {
        ClientCompat.Skin skin = dopplegangling$disguise();
        if (skin != null) {
            cir.setReturnValue(skin.cape);
        }
    }

    @Inject(method = "getElytraTextureLocation", at = @At("HEAD"), cancellable = true)
    private void dopplegangling$elytra(CallbackInfoReturnable<ResourceLocation> cir) {
        ClientCompat.Skin skin = dopplegangling$disguise();
        if (skin != null) {
            cir.setReturnValue(skin.elytra);
        }
    }
}
