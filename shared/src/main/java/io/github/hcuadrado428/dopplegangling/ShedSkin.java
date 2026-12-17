package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import io.github.hcuadrado428.dopplegangling.compat.OwnedEntity;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** La muda: la piel vacía que queda en el suelo al acabar un disfraz. Se deshace sola, de un golpe o al cepillarla. */
public final class ShedSkin extends OwnedEntity {
    public static final EntityType<ShedSkin> TYPE = EntityType.Builder.<ShedSkin>of(ShedSkin::new, MobCategory.MISC)
            .sized(0.9f, 0.15f).clientTrackingRange(6).noSave().build("shed_skin");

    private static final int FOUND_TICKS = 20 * 60 * 20;
    private static final int STROKES = 8, STROKE_TICKS = 4;

    /** Quién la llevaba puesta, o {@code null} si nadie la ha dejado ahí. No se envía a los clientes. */
    private Owner wearer;
    private boolean found;
    private int strokes, lastStroke;

    public ShedSkin(EntityType<ShedSkin> type, Level level) {
        super(type, level);
    }

    static void drop(ServerPlayer player, Owner owner) {
        if (Config.get().shedSkinSeconds == 0 || player.isSpectator()) {
            return;
        }
        ShedSkin skin = new ShedSkin(TYPE, player.level());
        skin.setOwner(owner);
        skin.wearer = Shearing.ownerOf(player);
        skin.moveTo(player.getX(), player.getY() + 0.1, player.getZ(), player.getYRot(), 0);
        player.level().addFreshEntity(skin);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1, 0.5f);
    }

    /** Una muda que no ha dejado nadie. */
    static void leave(ServerLevel level, Vec3 spot, float yaw, Owner owner) {
        ShedSkin skin = new ShedSkin(TYPE, level);
        skin.setOwner(owner);
        skin.found = true;
        skin.moveTo(spot.x, spot.y + 0.1, spot.z, yaw, 0);
        level.addFreshEntity(skin);
    }

    /** Con el cepillo, a veces sale un pelo de quien la llevaba puesta. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack brush = player.getItemInHand(hand);
        if (!brush.is(Items.BRUSH)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer cleaner && !isRemoved() && tickCount - lastStroke >= STROKE_TICKS) {
            lastStroke = tickCount;
            playSound(SoundEvents.BRUSH_GENERIC, 0.8f, 0.9f + 0.2f * random.nextFloat());
            ((ServerLevel) level()).sendParticles(new ItemParticleOption(ParticleTypes.ITEM, HairItem.of(getOwner())), getX(), getY() + 0.15, getZ(), 3, 0.3, 0.02, 0.3, 0.02);
            if (++strokes >= STROKES) {
                finish(cleaner, brush, hand);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private void finish(ServerPlayer cleaner, ItemStack brush, InteractionHand hand) {
        if (random.nextFloat() < Config.get().brushHairChance) {
            ItemStack hair = HairItem.of(wearer == null ? getOwner() : wearer);
            Compat.setDay(hair, (int) (level().getDayTime() / 24000));
            spawnAtLocation(hair);
        } else {
            cleaner.displayClientMessage(Component.translatable("message.dopplegangling.no_hair"), true);
        }
        if (!cleaner.getAbilities().instabuild) {
            Compat.damage(brush, cleaner, hand);
        }
        playSound(SoundEvents.WOOL_BREAK, 1, 0.6f);
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(0, Math.max(-1, getDeltaMovement().y - 0.04), 0);
        move(MoverType.SELF, getDeltaMovement());
        if (!level().isClientSide && tickCount > (found ? FOUND_TICKS : Config.get().shedSkinSeconds * 20)) {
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
