package io.github.hcuadrado428.dopplegangling.client;

import io.github.hcuadrado428.dopplegangling.Doubles;
import io.github.hcuadrado428.dopplegangling.Dopplegangling;
import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.compat.ClientCompat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Los amigos de Essential, si está instalado, para que sus skins puedan aparecer jugando solo. No se envían a nadie. */
final class EssentialFriends {
    private static final int CHECK_EVERY = 600;
    private static final int MAX = 20;
    private static boolean done = !FabricLoader.getInstance().isModLoaded("essential");
    private static int wait;

    private EssentialFriends() {
    }

    static void tick(Minecraft client) {
        if (done || !client.hasSingleplayerServer() || ++wait % CHECK_EVERY != 0) {
            return;
        }
        List<UUID> ids;
        try {
            ids = read();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            done = true;
            Dopplegangling.LOG.warn("No se puede leer la lista de amigos de Essential", e);
            return;
        }
        // La lista está vacía hasta que Essential se conecta.
        if (ids.isEmpty()) {
            return;
        }
        done = true;
        Collections.shuffle(ids);
        Util.backgroundExecutor().execute(() -> {
            List<Owner> found = new ArrayList<>();
            for (UUID id : ids.subList(0, Math.min(MAX, ids.size()))) {
                try {
                    Owner owner = ClientCompat.lookup(id);
                    if (owner != null && !owner.texture().isEmpty()) {
                        found.add(owner);
                        Doubles.friends = List.copyOf(found);
                    }
                } catch (RuntimeException e) {
                    Dopplegangling.LOG.warn("No se pudo descargar la skin de un amigo de Essential", e);
                }
            }
        });
    }

    private static List<UUID> read() throws ReflectiveOperationException {
        Object essential = Class.forName("gg.essential.Essential").getMethod("getInstance").invoke(null);
        Object connection = call(essential, "getConnectionManager");
        Object friends = connection == null ? null : call(call(connection, "getRelationshipManager"), "getFriends");
        List<UUID> out = new ArrayList<>();
        if (friends instanceof Map<?, ?> map) {
            for (Object key : map.keySet()) {
                if (key instanceof UUID id) {
                    out.add(id);
                }
            }
        }
        return out;
    }

    private static Object call(Object target, String method) throws ReflectiveOperationException {
        return target.getClass().getMethod(method).invoke(target);
    }
}
