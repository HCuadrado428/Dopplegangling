package io.github.hcuadrado428.dopplegangling.mixin.client;

import io.github.hcuadrado428.dopplegangling.Dopplegangling;
import io.github.hcuadrado428.dopplegangling.client.HairTints;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.BreakingItemParticle;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Los pelitos que caen al cortar tienen el color del pelo. El juego no tiñe estas partículas. */
@Mixin(BreakingItemParticle.class)
abstract class HairParticleMixin extends TextureSheetParticle {
    private HairParticleMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Inject(method = "<init>(Lnet/minecraft/client/multiplayer/ClientLevel;DDDLnet/minecraft/world/item/ItemStack;)V", at = @At("RETURN"))
    private void dopplegangling$tint(ClientLevel level, double x, double y, double z, ItemStack stack, CallbackInfo ci) {
        if (stack.is(Dopplegangling.HAIR)) {
            int color = HairTints.strand(stack, random.nextInt(64));
            setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
            scale(0.5f);
        }
    }
}
