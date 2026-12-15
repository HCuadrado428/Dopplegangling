package io.github.hcuadrado428.dopplegangling.mixin;

import io.github.hcuadrado428.dopplegangling.DisguiseHolder;
import io.github.hcuadrado428.dopplegangling.Disguises;
import io.github.hcuadrado428.dopplegangling.Owner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class PlayerMixin implements DisguiseHolder {
    @Unique
    private static final String DOPPLEGANGLING_TAG = "DoppelgangerOwner";
    @Unique
    private Owner dopplegangling$owner;
    @Unique
    private float dopplegangling$distortion;

    @Override
    public Owner dopplegangling$getOwner() {
        return dopplegangling$owner;
    }

    @Override
    public void dopplegangling$setOwner(Owner owner) {
        dopplegangling$owner = owner;
    }

    @Override
    public float dopplegangling$getDistortion() {
        return dopplegangling$distortion;
    }

    @Override
    public void dopplegangling$setDistortion(float distortion) {
        dopplegangling$distortion = distortion;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void dopplegangling$save(CompoundTag tag, CallbackInfo ci) {
        if (dopplegangling$owner != null) {
            tag.put(DOPPLEGANGLING_TAG, dopplegangling$owner.save());
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void dopplegangling$load(CompoundTag tag, CallbackInfo ci) {
        dopplegangling$owner = tag.contains(DOPPLEGANGLING_TAG) ? Owner.load(tag.getCompound(DOPPLEGANGLING_TAG)) : null;
    }

    @Inject(method = "getDisplayName", at = @At("HEAD"), cancellable = true)
    private void dopplegangling$name(CallbackInfoReturnable<Component> cir) {
        Component name = Disguises.displayName((Player) (Object) this);
        if (name != null) {
            cir.setReturnValue(name);
        }
    }
}
