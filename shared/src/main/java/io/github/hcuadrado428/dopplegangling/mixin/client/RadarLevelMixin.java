package io.github.hcuadrado428.dopplegangling.mixin.client;

import io.github.hcuadrado428.dopplegangling.client.Minimaps;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Los minimapas reciben las listas de entidades sin quienes llevan una careta. */
@Mixin(ClientLevel.class)
abstract class RadarLevelMixin {
    @Shadow
    @Final
    List<AbstractClientPlayer> players;

    @Inject(method = "entitiesForRendering", at = @At("RETURN"), cancellable = true)
    private void dopplegangling$entities(CallbackInfoReturnable<Iterable<Entity>> cir) {
        if (Minimaps.hidesAny(players) && Minimaps.isAsking()) {
            cir.setReturnValue(Minimaps.visible(cir.getReturnValue()));
        }
    }

    @Inject(method = "players", at = @At("HEAD"), cancellable = true)
    private void dopplegangling$players(CallbackInfoReturnable<List<AbstractClientPlayer>> cir) {
        if (Minimaps.hidesAny(players) && Minimaps.isAsking()) {
            cir.setReturnValue(Minimaps.visible(players));
        }
    }
}
