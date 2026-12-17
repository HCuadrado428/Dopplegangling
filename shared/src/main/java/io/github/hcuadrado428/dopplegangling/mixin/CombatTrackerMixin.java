package io.github.hcuadrado428.dopplegangling.mixin;

import io.github.hcuadrado428.dopplegangling.Diary;
import io.github.hcuadrado428.dopplegangling.Disguises;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CombatTracker.class)
abstract class CombatTrackerMixin {
    @Shadow
    @Final
    private LivingEntity mob;

    @Inject(method = "getDeathMessage", at = @At("HEAD"))
    private void dopplegangling$begin(CallbackInfoReturnable<Component> cir) {
        Disguises.beginDeathMessage(mob);
    }

    @Inject(method = "getDeathMessage", at = @At("RETURN"))
    private void dopplegangling$end(CallbackInfoReturnable<Component> cir) {
        Disguises.endDeathMessage();
        if (mob instanceof ServerPlayer player && player.isDeadOrDying()) {
            Diary.died(player, cir.getReturnValue());
        }
    }
}
