package io.github.hcuadrado428.dopplegangling.mixin;

import io.github.hcuadrado428.dopplegangling.Dopplegangling;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Para que las tolvas también puedan meter la poción. */
@Mixin(BrewingStandBlockEntity.class)
abstract class BrewingStandBlockEntityMixin {
    @Inject(method = "canPlaceItem", at = @At("HEAD"), cancellable = true)
    private void dopplegangling$allow(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (slot < 3 && stack.is(Dopplegangling.POTION)) {
            cir.setReturnValue(((BrewingStandBlockEntity) (Object) this).getItem(slot).isEmpty());
        }
    }
}
