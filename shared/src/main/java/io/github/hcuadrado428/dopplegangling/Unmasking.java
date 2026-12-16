package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.core.Rules;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Lo que se hace agachado y con la mano vacía: por la espalda arranca la máscara y de frente propone un dúo. */
public final class Unmasking {
    private Unmasking() {
    }

    static void init() {
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                entity instanceof Player target ? use(player, target, hand) : InteractionResult.PASS);
    }

    /**
     * El cliente no responde nada: si moviera el brazo, delataría a quien lleva una máscara de jugador, que no se ve.
     */
    public static InteractionResult use(Player player, Player victim, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || player.isSpectator() || !player.getItemInHand(hand).isEmpty()
                || !(player instanceof ServerPlayer thief) || !(victim instanceof ServerPlayer target) || !target.isAlive() || target.isSpectator()) {
            return InteractionResult.PASS;
        }
        ItemStack worn = target.getItemBySlot(EquipmentSlot.HEAD);
        boolean visible = worn.getItem() instanceof HidingMaskItem;
        if (!visible && !worn.is(Dopplegangling.MASK)) {
            return InteractionResult.PASS;
        }
        Config config = Config.get();
        if (!Rules.isBehind(target.getYRot(), thief.getX() - target.getX(), thief.getZ() - target.getZ(), config.backAngleDegrees)) {
            if (Duo.tryLink(thief, target)) {
                thief.swing(hand, true);
                return InteractionResult.SUCCESS;
            }
            if (visible && config.maskTearing) {
                thief.displayClientMessage(Component.translatable("message.dopplegangling.mask_not_behind"), true);
            }
            return InteractionResult.PASS;
        }
        if (!config.maskTearing) {
            return InteractionResult.PASS;
        }
        target.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        thief.setItemInHand(hand, worn);
        thief.swing(hand, true);
        target.level().playSound(null, target.getX(), target.getEyeY(), target.getZ(), SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 1.5f, 0.7f);
        target.displayClientMessage(Component.translatable("message.dopplegangling.mask_torn"), true);
        Awards.grant(thief, "unmasked");
        return InteractionResult.SUCCESS;
    }
}
