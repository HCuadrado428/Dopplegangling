package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Un libro firmado por el jugador que él no ha escrito. Lo que cuenta es verdad, menos la última página. */
public final class Diary {
    private Diary() {
    }

    /** @param found dónde va a estar el libro */
    public static ItemStack of(ServerPlayer player, BlockPos found) {
        DisguiseHolder.State state = ((DisguiseHolder) player).dopplegangling$state();
        String name = player.getGameProfile().getName();
        int today = today(player);
        List<Component> pages = new ArrayList<>();
        BlockPos bed = player.getRespawnPosition();
        pages.add(bed == null ? page("no_bed") : page("bed", bed.getX(), bed.getY(), bed.getZ()));
        Component death = state.deathMessage.isEmpty() ? null : Compat.textFromJson(player.server, state.deathMessage);
        if (death != null) {
            pages.add(page("death", state.deathDay, death));
        }
        pages.add(page("count", today, player.getStats().getValue(Stats.CUSTOM.get(Stats.MOB_KILLS)), player.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP)) + 1));
        pages.add(page("follow", today, found.getX(), found.getY(), found.getZ()));
        pages.add(page("future", today + 3 + player.getRandom().nextInt(5), name));
        return Compat.book("Diario", name, Component.translatable("item.dopplegangling.diary").withStyle(style -> style.withItalic(false)), pages);
    }

    private static Component page(String key, Object... args) {
        for (int i = 0; i < args.length; i++) {
            args[i] = args[i] instanceof Component ? args[i] : String.valueOf(args[i]);
        }
        return Component.translatable("diary.dopplegangling." + key, args);
    }

    private static int today(ServerPlayer player) {
        return (int) (player.serverLevel().getDayTime() / 24000);
    }

    /** Guarda cómo ha muerto, con el mismo texto que sale en el chat. */
    public static void died(ServerPlayer player, Component message) {
        DisguiseHolder.State state = ((DisguiseHolder) player).dopplegangling$state();
        state.deathMessage = Compat.textToJson(player.server, message);
        state.deathDay = today(player);
    }
}
