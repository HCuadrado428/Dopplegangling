package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;
import java.util.UUID;

/** Los logros. Ninguno se anuncia en el chat, porque delataría a quien lo consigue. */
final class Awards {
    private static final String DONE = "done";
    private static final int CUSTOMERS = 5;

    private Awards() {
    }

    static void grant(ServerPlayer player, String name) {
        Compat.award(player, name, DONE);
    }

    static void cutHair(ServerPlayer cutter, ServerPlayer victim) {
        grant(cutter, "root");
        if (Disguises.get(victim) != null) {
            grant(cutter, "dark_roots");
        }
        Set<UUID> customers = ((DisguiseHolder) cutter).dopplegangling$state().customers;
        if (customers.size() < CUSTOMERS && customers.add(victim.getUUID())) {
            Compat.award(cutter, "hairdresser", "customer_" + customers.size());
        }
    }

    static void wearMask(ServerPlayer player, String mask) {
        Compat.award(player, "masquerade", mask);
    }
}
