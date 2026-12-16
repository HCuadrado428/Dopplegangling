package io.github.hcuadrado428.dopplegangling.mixin;

import io.github.hcuadrado428.dopplegangling.HidingMaskItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Señala qué sonidos son pasos, para que {@link PlayerMixin} los reconozca. */
@Mixin(Entity.class)
abstract class EntityMixin {
    @Inject(method = "walkingStepSound", at = @At("HEAD"))
    private void dopplegangling$beginStep(BlockPos pos, BlockState block, CallbackInfo ci) {
        HidingMaskItem.beginStep((Entity) (Object) this);
    }

    @Inject(method = "walkingStepSound", at = @At("RETURN"))
    private void dopplegangling$endStep(BlockPos pos, BlockState block, CallbackInfo ci) {
        HidingMaskItem.endStep((Entity) (Object) this);
    }
}
