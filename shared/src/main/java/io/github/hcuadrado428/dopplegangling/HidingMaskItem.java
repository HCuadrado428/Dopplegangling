package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import io.github.hcuadrado428.dopplegangling.compat.VersionedItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/** Careta que oculta a quien la lleva: ni nombre, ni minimapas, ni pasos salvo de muy cerca. No protege. */
public final class HidingMaskItem extends VersionedItem implements Equipable {
    /** A cuántos bloques envía el juego un paso normal. */
    private static final double STEP_DISTANCE = 16;
    /** Jugador cuyos pasos están sonando ahora mismo. Solo se usa en el hilo del servidor. */
    private static Player walking;

    public HidingMaskItem(Properties properties) {
        super(properties);
    }

    /** @return si es un jugador con una de estas caretas puesta. Vale para el servidor y para el cliente. */
    public static boolean hides(Entity entity) {
        return entity instanceof Player player && player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof HidingMaskItem;
    }

    /** @return si una persona concreta no debe enterarse de quién es ni dónde está. La pareja de un dúo sí lo sabe. */
    public static boolean hides(Entity entity, Player viewer) {
        return hides(entity) && !Duo.paired((Player) entity, viewer);
    }

    static void tick(ServerPlayer player) {
        if (hides(player)) {
            Awards.wearMask(player, BuiltInRegistries.ITEM.getKey(player.getItemBySlot(EquipmentSlot.HEAD).getItem()).getPath());
        }
    }

    public static void beginStep(Entity entity) {
        if (!entity.level().isClientSide) {
            walking = hides(entity) ? (Player) entity : null;
        }
    }

    public static void endStep(Entity entity) {
        if (!entity.level().isClientSide) {
            walking = null;
        }
    }

    /** Envía un paso solo a quien esté muy cerca, y a la distancia normal a su pareja. @return {@code false} si el sonido no es un paso que haya que ocultar */
    public static boolean muffle(Player player, SoundEvent sound, float volume, float pitch) {
        if (player.level().isClientSide || player != walking) {
            return false;
        }
        double near = Config.get().hidingMaskStepDistance;
        ClientboundSoundPacket packet = new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), player.getSoundSource(),
                player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong());
        for (Player other : player.level().players()) {
            double range = Duo.paired(player, other) ? Math.max(near, STEP_DISTANCE) : near;
            if (other != player && other.distanceToSqr(player) <= range * range) {
                ((ServerPlayer) other).connection.send(packet);
            }
        }
        return true;
    }

    @Override
    protected void addTooltip(ItemStack stack, List<Component> lines) {
        lines.add(Component.translatable("item.dopplegangling.hiding_mask.info").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.dopplegangling.hiding_mask.mobs").withStyle(ChatFormatting.GRAY));
        Owner partner = Compat.getOwner(stack);
        if (partner != null) {
            lines.add(Component.translatable("item.dopplegangling.hiding_mask." + (Compat.isMourning(stack) ? "mourning" : "duo"), partner.name())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }
}
