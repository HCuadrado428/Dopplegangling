package io.github.hcuadrado428.dopplegangling.client;

import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.SyncMessage;
import io.github.hcuadrado428.dopplegangling.compat.ClientCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Los disfraces que el servidor ha contado a este cliente. */
public final class ClientDisguises {
    private static final float SPEED = 0.15f;
    private static final Map<UUID, Entry> ENTRIES = new HashMap<>();

    private static final class Entry {
        private Owner owner;
        private boolean tab;
        private float target, value, previous;
        /** El cambio de aspecto en curso, o {@code null}. */
        private Melt melt;
    }

    private ClientDisguises() {
    }

    static void accept(SyncMessage message) {
        if (message.distortion() == SyncMessage.END) {
            ENTRIES.remove(message.player());
            return;
        }
        Entry entry = ENTRIES.get(message.player());
        if (message.owner() != null) {
            ResourceLocation before = message.fresh() ? texture(message.player(), entry) : null;
            entry = new Entry();
            entry.melt = before == null ? null : new Melt(before);
            entry.owner = message.owner();
            entry.tab = message.tab();
            ENTRIES.put(message.player(), entry);
            CpmClient.offerModel(entry.owner, message.model());
        }
        if (entry != null) {
            entry.target = message.distortion();
        }
    }

    /** El aspecto que tiene ahora un jugador, sin deformar. */
    private static ResourceLocation texture(UUID player, Entry entry) {
        if (entry != null) {
            return ClientCompat.skinTexture(entry.owner);
        }
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(player);
        return info == null ? null : ClientCompat.skinTexture(info);
    }

    /** @return el cambio de aspecto en curso, o {@code null} si ha terminado */
    static Melt melt(UUID player) {
        Entry entry = ENTRIES.get(player);
        if (entry != null && entry.melt != null && entry.melt.isOver()) {
            entry.melt = null;
        }
        return entry == null ? null : entry.melt;
    }

    static void tick() {
        for (Entry entry : ENTRIES.values()) {
            entry.previous = entry.value;
            entry.value = Mth.approach(entry.value, entry.target, SPEED);
        }
    }

    static void clear() {
        ENTRIES.clear();
    }

    public static Owner owner(UUID player) {
        Entry entry = ENTRIES.get(player);
        return entry == null ? null : entry.owner;
    }

    /** Como {@link #owner}, pero solo si el servidor permite cambiar también la lista de jugadores. */
    public static Owner tabOwner(UUID player) {
        Entry entry = ENTRIES.get(player);
        return entry == null || !entry.tab ? null : entry.owner;
    }

    /** Deformación que se aplica al cuerpo: la del disfraz o la del cambio de aspecto. */
    public static float bend(UUID player, float partialTick) {
        Melt melt = melt(player);
        return Math.max(distortion(player, partialTick), melt == null ? 0 : melt.bend());
    }

    public static float distortion(UUID player, float partialTick) {
        Entry entry = ENTRIES.get(player);
        return entry == null ? 0 : Mth.lerp(partialTick, entry.previous, entry.value);
    }
}
