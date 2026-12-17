package io.github.hcuadrado428.dopplegangling.mixin;

import io.github.hcuadrado428.dopplegangling.DisguiseHolder;
import io.github.hcuadrado428.dopplegangling.Disguises;
import io.github.hcuadrado428.dopplegangling.HidingMaskItem;
import io.github.hcuadrado428.dopplegangling.Owner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class PlayerMixin implements DisguiseHolder {
    @Unique
    private static final String DOPPLEGANGLING_TAG = "DoppelgangerOwner";
    @Unique
    private static final String DOPPLEGANGLING_CUSTOMERS = "DoppelgangerCustomers";
    @Unique
    private static final String DOPPLEGANGLING_POTIONS = "DoppelgangerPotions";
    @Unique
    private static final String DOPPLEGANGLING_DEATH = "DoppelgangerDeath";
    @Unique
    private static final String DOPPLEGANGLING_DEATH_DAY = "DoppelgangerDeathDay";
    @Unique
    private static final String DOPPLEGANGLING_DOORS = "DoppelgangerDoors";
    @Unique
    private final State dopplegangling$state = new State();

    @Override
    public State dopplegangling$state() {
        return dopplegangling$state;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void dopplegangling$save(CompoundTag tag, CallbackInfo ci) {
        Owner potion = Disguises.potion((Player) (Object) this);
        if (potion != null) {
            tag.put(DOPPLEGANGLING_TAG, potion.save());
        }
        ListTag customers = new ListTag();
        dopplegangling$state.customers().forEach(id -> customers.add(NbtUtils.createUUID(id)));
        tag.put(DOPPLEGANGLING_CUSTOMERS, customers);
        tag.putInt(DOPPLEGANGLING_POTIONS, dopplegangling$state.potions);
        tag.putString(DOPPLEGANGLING_DEATH, dopplegangling$state.deathMessage);
        tag.putInt(DOPPLEGANGLING_DEATH_DAY, dopplegangling$state.deathDay);
        tag.putLongArray(DOPPLEGANGLING_DOORS, dopplegangling$state.doors());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void dopplegangling$load(CompoundTag tag, CallbackInfo ci) {
        Disguises.load((Player) (Object) this, tag.contains(DOPPLEGANGLING_TAG) ? Owner.load(tag.getCompound(DOPPLEGANGLING_TAG)) : null);
        dopplegangling$state.potions = tag.getInt(DOPPLEGANGLING_POTIONS);
        dopplegangling$state.deathMessage = tag.getString(DOPPLEGANGLING_DEATH);
        dopplegangling$state.deathDay = tag.getInt(DOPPLEGANGLING_DEATH_DAY);
        dopplegangling$state.loadDoors(tag.getLongArray(DOPPLEGANGLING_DOORS));
        for (Tag id : tag.getList(DOPPLEGANGLING_CUSTOMERS, Tag.TAG_INT_ARRAY)) {
            dopplegangling$state.customers().add(NbtUtils.loadUUID(id));
        }
    }

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float dopplegangling$monsterDamage(float amount, DamageSource source) {
        return Disguises.damage((Player) (Object) this, source.getEntity(), amount);
    }

    @Inject(method = "playSound", at = @At("HEAD"), cancellable = true)
    private void dopplegangling$muffleStep(SoundEvent sound, float volume, float pitch, CallbackInfo ci) {
        if (HidingMaskItem.muffle((Player) (Object) this, sound, volume, pitch)) {
            ci.cancel();
        }
    }

    @Inject(method = "getDisplayName", at = @At("HEAD"), cancellable = true)
    private void dopplegangling$name(CallbackInfoReturnable<Component> cir) {
        Component name = Disguises.displayName((Player) (Object) this);
        if (name != null) {
            cir.setReturnValue(name);
        }
    }
}
