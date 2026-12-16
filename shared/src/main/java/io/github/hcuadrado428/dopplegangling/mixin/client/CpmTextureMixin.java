package io.github.hcuadrado428.dopplegangling.mixin.client;

import io.github.hcuadrado428.dopplegangling.client.cpm.CpmTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.tom.cpm.client.PlayerRenderManager$RDH", remap = false)
abstract class CpmTextureMixin {
    @Inject(method = "bindTexture(Lcom/tom/cpm/client/ModelTexture;Lcom/tom/cpm/shared/skin/TextureProvider;)V", at = @At("TAIL"), require = 0)
    private void dopplegangling$rot(@Coerce Object chosen, @Coerce Object provider, CallbackInfo ci) {
        CpmTextures.replace(chosen, provider);
    }
}
