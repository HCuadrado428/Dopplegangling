package io.github.hcuadrado428.dopplegangling.compat;

import io.github.hcuadrado428.dopplegangling.Owner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Entidad que cuenta a los clientes a quién pertenece. La forma de declarar sus datos cambia entre versiones. */
public abstract class OwnedEntity extends Entity {
    private static final EntityDataAccessor<CompoundTag> OWNER = SynchedEntityData.defineId(OwnedEntity.class, EntityDataSerializers.COMPOUND_TAG);

    protected OwnedEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, new CompoundTag());
    }

    /** @return el dueño, o {@code null} si todavía no se conoce */
    public Owner getOwner() {
        return Owner.load(entityData.get(OWNER));
    }

    public void setOwner(Owner owner) {
        entityData.set(OWNER, owner.save());
    }
}
