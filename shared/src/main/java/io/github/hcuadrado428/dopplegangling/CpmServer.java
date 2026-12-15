package io.github.hcuadrado428.dopplegangling;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;

/**
 * Lee el modelo que un jugador tiene puesto en Customizable Player Models.
 * Su API no permite consultarlo, así que se hace por reflexión y, si cambia, el mod sigue sin él.
 */
public final class CpmServer {
    private static boolean available = FabricLoader.getInstance().isModLoaded("cpm");

    private CpmServer() {
    }

    /** @return el modelo enviado por el jugador al servidor, o {@code null} si no hay o si lo lleva dentro de la skin */
    public static byte[] modelOf(ServerPlayer player) {
        if (!available) {
            return null;
        }
        try {
            Object data = Class.forName("com.tom.cpm.shared.network.NetH$ServerNetH").getMethod("cpm$getEncodedModelData").invoke(player.connection);
            return data == null ? null : (byte[]) data.getClass().getField("data").get(data);
        } catch (ReflectiveOperationException | RuntimeException e) {
            available = false;
            Dopplegangling.LOG.warn("Esta versión de Customizable Player Models no es compatible: no se copiarán sus modelos", e);
            return null;
        }
    }
}
