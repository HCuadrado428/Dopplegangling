package io.github.hcuadrado428.dopplegangling.mixin.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.hcuadrado428.dopplegangling.client.PixelSource;
import io.github.hcuadrado428.dopplegangling.client.SkinPixels;
import net.minecraft.client.renderer.texture.HttpTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Guarda una copia de los píxeles de cada skin descargada antes de que pasen a la tarjeta gráfica. */
@Mixin(HttpTexture.class)
abstract class HttpTextureMixin implements PixelSource {
    @Unique
    private volatile int[] dopplegangling$pixels;

    @Override
    public int[] dopplegangling$getPixels() {
        return dopplegangling$pixels;
    }

    @Inject(method = "processLegacySkin", at = @At("RETURN"))
    private void dopplegangling$keep(NativeImage raw, CallbackInfoReturnable<NativeImage> cir) {
        NativeImage skin = cir.getReturnValue();
        if (skin != null) {
            dopplegangling$pixels = SkinPixels.copy(skin, 64, 64, 0, 0, 64);
        }
    }
}
