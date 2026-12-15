package io.github.hcuadrado428.dopplegangling.mixin;

import io.github.hcuadrado428.dopplegangling.Brewing;
import io.github.hcuadrado428.dopplegangling.Dopplegangling;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionBrewing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PotionBrewing.class)
abstract class PotionBrewingMixin {
    @Inject(method = "isIngredient", at = @At("HEAD"), cancellable = true)
    private static void dopplegangling$ingredient(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.is(Dopplegangling.HAIR)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "hasMix", at = @At("HEAD"), cancellable = true)
    private static void dopplegangling$hasMix(ItemStack bottle, ItemStack ingredient, CallbackInfoReturnable<Boolean> cir) {
        if (!Brewing.mix(bottle, ingredient).isEmpty()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mix", at = @At("HEAD"), cancellable = true)
    private static void dopplegangling$mix(ItemStack ingredient, ItemStack bottle, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack result = Brewing.mix(bottle, ingredient);
        if (!result.isEmpty()) {
            cir.setReturnValue(result);
        }
    }
}
