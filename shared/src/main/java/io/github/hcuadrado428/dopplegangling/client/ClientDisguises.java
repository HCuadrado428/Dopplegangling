package io.github.hcuadrado428.dopplegangling.client;

import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.SyncMessage;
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
            entry = new Entry();
            entry.owner = message.owner();
            entry.tab = message.tab();
            ENTRIES.put(message.player(), entry);
            CpmClient.offerModel(entry.owner, message.model());
        }
        if (entry != null) {
            entry.target = message.distortion();
        }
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

    public static float distortion(UUID player, float partialTick) {
        Entry entry = ENTRIES.get(player);
        return entry == null ? 0 : Mth.lerp(partialTick, entry.previous, entry.value);
    }
}
