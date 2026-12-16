package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.OwnedEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;

/** La muda: la piel vacía que queda en el suelo al acabar un disfraz. Se deshace sola o de un golpe. */
public final class ShedSkin extends OwnedEntity {
    public static final EntityType<ShedSkin> TYPE = EntityType.Builder.<ShedSkin>of(ShedSkin::new, MobCategory.MISC)
            .sized(0.9f, 0.15f).clientTrackingRange(6).noSave().build("shed_skin");

    public ShedSkin(EntityType<ShedSkin> type, Level level) {
        super(type, level);
    }

    static void drop(ServerPlayer player, Owner owner) {
        if (Config.get().shedSkinSeconds == 0 || player.isSpectator()) {
            return;
        }
        ShedSkin skin = new ShedSkin(TYPE, player.level());
        skin.setOwner(owner);
        skin.moveTo(player.getX(), player.getY() + 0.1, player.getZ(), player.getYRot(), 0);
        player.level().addFreshEntity(skin);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1, 0.5f);
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(0, Math.max(-1, getDeltaMovement().y - 0.04), 0);
        move(MoverType.SELF, getDeltaMovement());
        if (!level().isClientSide && tickCount > Config.get().shedSkinSeconds * 20) {
            discard();
        }
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !isRemoved()) {
            playSound(SoundEvents.WOOL_BREAK, 1, 0.6f);
            if (source.getEntity() instanceof ServerPlayer player) {
                Awards.grant(player, "shed_skin");
            }
            discard();
        }
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
