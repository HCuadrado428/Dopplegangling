package io.github.hcuadrado428.dopplegangling;

import com.google.gson.Gson;
import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Quién ha entrado alguna vez en el mundo, y con qué skin. Se guarda para poder usarla aunque no esté conectado. */
final class KnownPlayers {
    private static final int MAX = 300;
    private static final Gson GSON = new Gson();
    private static final Map<UUID, Owner> PLAYERS = new LinkedHashMap<>();

    private KnownPlayers() {
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve(Dopplegangling.ID).resolve("players.json");
    }

    static void load(MinecraftServer server) {
        PLAYERS.clear();
        Path file = file(server);
        if (!Files.exists(file)) {
            return;
        }
        try {
            Owner[] read = GSON.fromJson(Files.readString(file), Owner[].class);
            for (Owner owner : read == null ? new Owner[0] : read) {
                if (owner != null && owner.id() != null && owner.name() != null && owner.texture() != null && owner.signature() != null && owner.model() != null) {
                    PLAYERS.put(owner.id(), owner);
                }
            }
        } catch (IOException | RuntimeException e) {
            Dopplegangling.LOG.warn("No se pudo leer {}", file, e);
        }
    }

    static void remember(ServerPlayer player) {
        Owner now = Compat.ownerOf(player.getGameProfile()), before = PLAYERS.remove(player.getUUID());
        PLAYERS.put(player.getUUID(), now);
        if (PLAYERS.size() > MAX) {
            PLAYERS.remove(PLAYERS.keySet().iterator().next());
        }
        if (now.equals(before)) {
            return;
        }
        Path file = file(player.server);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(PLAYERS.values()));
        } catch (IOException e) {
            Dopplegangling.LOG.warn("No se pudo guardar {}", file, e);
        }
    }

    static List<Owner> all() {
        return new ArrayList<>(PLAYERS.values());
    }
}
