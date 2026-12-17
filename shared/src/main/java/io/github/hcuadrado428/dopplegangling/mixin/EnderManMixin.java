package io.github.hcuadrado428.dopplegangling.mixin;

import io.github.hcuadrado428.dopplegangling.HidingMaskItem;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Con una careta se puede mirar a un enderman a los ojos, como con una calabaza. */
@Mixin(EnderMan.class)
abstract class EnderManMixin {
    @Inject(method = "isLookingAtMe", at = @At("HEAD"), cancellable = true)
    private void dopplegangling$mask(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (HidingMaskItem.hides(player)) {
            cir.setReturnValue(false);
        }
    }
}
