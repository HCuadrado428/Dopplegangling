package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * La comedia y la tragedia vinculadas. Cada careta guarda quién es su pareja, así que el vínculo solo vale
 * mientras los dos llevan puestas las suyas, y el cliente puede saberlo sin recibir nada más.
 */
public final class Duo {
    private static final int ASK_TICKS = 200;
    private static final int REMIND_TICKS = 20;
    private static final int PULSE_TICKS = 24;
    private static final int TEAR_TICKS = 8;
    private static final float WEAK = 0.3f;
    private static final double REUNION_DISTANCE = 3;

    private Duo() {
    }

    private static DisguiseHolder.State state(ServerPlayer player) {
        return ((DisguiseHolder) player).dopplegangling$state();
    }

    private static ItemStack mask(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD);
    }

    private static boolean isTheatre(ItemStack stack) {
        return stack.is(Dopplegangling.COMEDY_MASK) || stack.is(Dopplegangling.TRAGEDY_MASK);
    }

    private static boolean match(Player a, Player b) {
        return isTheatre(mask(a)) && isTheatre(mask(b)) && mask(a).getItem() != mask(b).getItem();
    }

    private static boolean pointsTo(Player wearer, Player other) {
        Owner partner = Compat.getOwner(mask(wearer));
        return partner != null && partner.id().equals(other.getUUID());
    }

    /** @return si llevan puestas una comedia y una tragedia vinculadas entre sí. Vale para el servidor y para el cliente. */
    public static boolean paired(Player a, Player b) {
        return a != null && b != null && match(a, b) && pointsTo(a, b) && pointsTo(b, a);
    }

    /** Propone el dúo o acepta el que le han propuesto. @return si los dos podían formarlo */
    static boolean tryLink(ServerPlayer player, ServerPlayer target) {
        if (!match(player, target)) {
            return false;
        }
        if (paired(player, target)) {
            return true;
        }
        int now = player.server.getTickCount();
        DisguiseHolder.State mine = state(player), other = state(target);
        if (player.getUUID().equals(other.asked) && now < other.askedUntil) {
            mine.asked = null;
            other.asked = null;
            link(player, target);
            link(target, player);
            return true;
        }
        boolean repeated = target.getUUID().equals(mine.asked) && now < mine.askedUntil - ASK_TICKS + REMIND_TICKS;
        if (!repeated) {
            mine.asked = target.getUUID();
            mine.askedUntil = now + ASK_TICKS;
            player.displayClientMessage(Component.translatable("message.dopplegangling.duo_asked"), true);
            target.displayClientMessage(Component.translatable("message.dopplegangling.duo_offer"), true);
        }
        return true;
    }

    private static void link(ServerPlayer player, ServerPlayer partner) {
        String name = partner.getDisplayName().getString();
        Compat.setOwner(mask(player), new Owner(partner.getUUID(), name, "", ""), false);
        Compat.setMourning(mask(player), false);
        player.displayClientMessage(Component.translatable("message.dopplegangling.duo_linked", name), true);
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5f, 1);
        Awards.grant(player, "duo");
    }

    static void tick(ServerPlayer player, int now) {
        DisguiseHolder.State state = state(player);
        ItemStack mask = mask(player);
        Owner bond = isTheatre(mask) ? Compat.getOwner(mask) : null;
        ServerPlayer partner = bond == null ? null : player.server.getPlayerList().getPlayer(bond.id());
        boolean together = paired(player, partner);
        state.partner = together ? partner.getUUID() : null;
        if (together && partner.isAlive()) {
            feel(player, partner, now);
        } else {
            state.partnerHealth = 0;
        }
        if (bond != null && Compat.isMourning(mask)) {
            mourn(player, partner, mask, now);
        }
    }

    /** Se oye el corazón de la pareja cuando la hieren, y sin parar si le queda poca vida. */
    private static void feel(ServerPlayer player, ServerPlayer partner, int now) {
        float before = state(player).partnerHealth;
        float health = partner.getHealth();
        state(player).partnerHealth = health;
        float part = health / partner.getMaxHealth();
        if (health < before || part <= WEAK && now % PULSE_TICKS == 0) {
            player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.5f + 1.5f * (1 - part), 1);
        }
    }

    /** Hay que llamarlo cuando alguien muere: si iba en pareja, la careta de la otra persona cambia. */
    static void onDeath(ServerPlayer dead) {
        DisguiseHolder.State state = state(dead);
        ServerPlayer survivor = state.partner == null ? null : dead.server.getPlayerList().getPlayer(state.partner);
        state.partner = null;
        if (survivor == null || !survivor.isAlive() || !isTheatre(mask(survivor)) || !pointsTo(survivor, dead)) {
            return;
        }
        Compat.setMourning(mask(survivor), true);
        survivor.level().playSound(null, survivor.getX(), survivor.getY(), survivor.getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.5f, 0.5f);
    }

    private static void mourn(ServerPlayer player, ServerPlayer partner, ItemStack mask, int now) {
        if (partner != null && partner.isAlive() && !partner.isSpectator() && partner.level() == player.level() && partner.distanceTo(player) <= REUNION_DISTANCE) {
            Compat.setMourning(mask, false);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5f, 1.2f);
            return;
        }
        if (now % TEAR_TICKS == 0 && mask.is(Dopplegangling.TRAGEDY_MASK)) {
            cry(player, now / TEAR_TICKS % 2 == 0 ? 1 : -1);
        }
    }

    /** Una lágrima por debajo de un ojo de la careta. Quien la lleva no la ve, porque le taparía la vista. */
    private static void cry(ServerPlayer player, int side) {
        Vec3 front = Vec3.directionFromRotation(0, player.getYHeadRot());
        double x = player.getX() + front.x * 0.38 - front.z * 0.15 * side;
        double z = player.getZ() + front.z * 0.38 + front.x * 0.15 * side;
        for (ServerPlayer viewer : player.serverLevel().players()) {
            if (viewer != player) {
                player.serverLevel().sendParticles(viewer, ParticleTypes.FALLING_WATER, false, x, player.getEyeY() - 0.05, z, 1, 0, 0, 0, 0);
            }
        }
    }
}
