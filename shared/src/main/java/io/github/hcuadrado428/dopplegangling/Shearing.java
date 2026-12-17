package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import io.github.hcuadrado428.dopplegangling.core.Rules;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Cortar el pelo: agachado, con tijeras y por la espalda. */
public final class Shearing {
    /** Tick del servidor en el que se cortó el pelo por última vez a cada jugador. */
    private static final Map<UUID, Integer> LAST_CUT = new HashMap<>();

    private Shearing() {
    }

    static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> LAST_CUT.clear());
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                entity instanceof Player victim ? tryCut(player, victim, hand) : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (player.isSpectator() || !state.is(Blocks.WATER_CAULDRON) || !isHairy(player.getItemInHand(hand))) {
                return InteractionResult.PASS;
            }
            if (player instanceof ServerPlayer washer) {
                LayeredCauldronBlock.lowerFillLevel(state, level, hit.getBlockPos());
                wash(washer, washer.getItemInHand(hand));
            }
            return InteractionResult.SUCCESS;
        });
    }

    /** Si a unas tijeras les quedan pelos de la última persona. */
    public static boolean isHairy(ItemStack stack) {
        return stack.is(Items.SHEARS) && Compat.getOwner(stack) != null;
    }

    private static void wash(ServerPlayer player, ItemStack shears) {
        Compat.clearOwner(shears);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.4f, 1.4f);
    }

    /** Las tijeras también se limpian al meterse en el agua con ellas en la mano. */
    static void tick(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.isInWater() && isHairy(player.getItemInHand(hand))) {
                wash(player, player.getItemInHand(hand));
            }
        }
    }

    /** Sale a los pies de quien corta y solo esa persona puede recogerlo, aunque la víctima esté pegada a ella. */
    private static void drop(ServerPlayer cutter, ItemStack hair) {
        ItemEntity item = new ItemEntity(cutter.level(), cutter.getX(), cutter.getY() + 0.5, cutter.getZ(), hair, 0, 0, 0);
        item.setTarget(cutter.getUUID());
        item.setNoPickUpDelay();
        cutter.level().addFreshEntity(item);
    }

    /** Los pelitos que caen de la nuca. El cliente los tiñe. */
    private static void scatter(ServerPlayer target, ItemStack hair) {
        Vec3 front = Vec3.directionFromRotation(0, target.getYHeadRot());
        target.serverLevel().sendParticles(new ItemParticleOption(ParticleTypes.ITEM, hair),
                target.getX() - front.x * 0.3, target.getEyeY() - 0.05, target.getZ() - front.z * 0.3, 16, 0.12, 0.1, 0.12, 0.03);
    }

    static Owner ownerOf(ServerPlayer player) {
        Owner owner = Compat.ownerOf(player.getGameProfile());
        byte[] model = CpmServer.modelOf(player);
        return model == null ? owner : owner.withModel(ModelStore.put(player.server, model));
    }

    public static InteractionResult tryCut(Player player, Player victim, InteractionHand hand) {
        ItemStack shears = player.getItemInHand(hand);
        if (!player.isShiftKeyDown() || player.isSpectator() || !shears.is(Items.SHEARS)) {
            return InteractionResult.PASS;
        }
        // El cliente solo mueve el brazo: las reglas las decide el servidor.
        if (!(player instanceof ServerPlayer cutter) || !(victim instanceof ServerPlayer target)) {
            return InteractionResult.SUCCESS;
        }
        Config config = Config.get();
        if (!config.hairCutting || !target.isAlive() || target.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (!Rules.isBehind(target.getYRot(), cutter.getX() - target.getX(), cutter.getZ() - target.getZ(), config.backAngleDegrees)) {
            cutter.displayClientMessage(Component.translatable("message.dopplegangling.not_behind"), true);
            return InteractionResult.PASS;
        }
        int now = cutter.server.getTickCount();
        Integer last = LAST_CUT.get(target.getUUID());
        if (last != null && now - last < config.hairCooldownSeconds * 20) {
            if (now - last > 5) {
                cutter.displayClientMessage(Component.translatable("message.dopplegangling.cooldown"), true);
            }
            return InteractionResult.PASS;
        }
        LAST_CUT.put(target.getUUID(), now);
        // Siempre el pelo real: cortárselo a un impostor lo desenmascara.
        ItemStack hair = HairItem.of(ownerOf(target));
        // El mismo número de día que enseña F3.
        Compat.setDay(hair, (int) (cutter.level().getDayTime() / 24000));
        scatter(target, hair);
        drop(cutter, hair);
        target.level().playSound(null, target.getX(), target.getY() + 1.5, target.getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1, 1.2f);
        Awards.cutHair(cutter, target);
        Compat.setOwner(shears, Compat.getOwner(hair), false);
        if (!cutter.getAbilities().instabuild) {
            Compat.damage(shears, cutter, hand);
        }
        return InteractionResult.SUCCESS;
    }
}
