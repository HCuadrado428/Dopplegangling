package io.github.hcuadrado428.dopplegangling;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Modelos de Customizable Player Models robados junto al pelo. Se guardan en el mundo para no cargar el objeto con ellos. */
public final class ModelStore {
    public static final int MAX_BYTES = 512 * 1024;

    private ModelStore() {
    }

    private static Path file(MinecraftServer server, String key) {
        return server.getWorldPath(LevelResource.ROOT).resolve(Dopplegangling.ID).resolve("models").resolve(key + ".bin");
    }

    /** @return la clave con la que recuperarlo, o vacío si no se ha podido guardar */
    public static String put(MinecraftServer server, byte[] model) {
        if (model.length == 0 || model.length > MAX_BYTES) {
            return "";
        }
        try {
            String key = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(model));
            Path file = file(server, key);
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                Files.write(file, model);
            }
            return key;
        } catch (IOException | NoSuchAlgorithmException e) {
            Dopplegangling.LOG.warn("No se pudo guardar un modelo de CPM", e);
            return "";
        }
    }

    /** @return el modelo, o {@code null} si no hay */
    public static byte[] get(MinecraftServer server, String key) {
        // La clave viene de un objeto, que un jugador en creativo puede falsificar: solo se admite un hash.
        if (!key.matches("[0-9a-f]{64}")) {
            return null;
        }
        try {
            Path file = file(server, key);
            return Files.exists(file) && Files.size(file) <= MAX_BYTES ? Files.readAllBytes(file) : null;
        } catch (IOException e) {
            Dopplegangling.LOG.warn("No se pudo leer un modelo de CPM", e);
            return null;
        }
    }
}
