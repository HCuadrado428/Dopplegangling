package io.github.hcuadrado428.dopplegangling.client;

import com.mojang.authlib.GameProfile;
import io.github.hcuadrado428.dopplegangling.Dopplegangling;
import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Hace que Customizable Player Models dibuje a un impostor con el modelo del original.
 * Mientras el disfraz está roto se le da un perfil sin modelo, y entonces se ve la skin deformada.
 */
public final class CpmClient {
    /** Datos que CPM lee como "este jugador no tiene modelo". */
    private static final byte[] NO_MODEL = {0};
    private static boolean available = FabricLoader.getInstance().isModLoaded("cpm");
    private static final Map<Owner, GameProfile> PROFILES = new HashMap<>();
    private static final Map<Owner, GameProfile> EMPTY = new HashMap<>();

    private CpmClient() {
    }

    static void clear() {
        PROFILES.clear();
        EMPTY.clear();
    }

    /** @return el perfil con el que CPM debe dibujar a este jugador, o {@code null} si no va disfrazado */
    public static GameProfile profileFor(UUID player) {
        Owner owner = ClientDisguises.owner(player);
        if (owner == null) {
            return null;
        }
        return MonsterTextures.isBroken(player) ? EMPTY.computeIfAbsent(owner, CpmClient::empty) : original(owner);
    }

    /** Si el original está conectado se usa su perfil actual, que es el que CPM ya tiene cargado. */
    private static GameProfile original(Owner owner) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(owner.id());
        return info != null ? info.getProfile() : PROFILES.computeIfAbsent(owner, Compat::profile);
    }

    private static GameProfile empty(Owner owner) {
        UUID id = UUID.nameUUIDFromBytes((Dopplegangling.ID + ":" + owner.id()).getBytes(StandardCharsets.UTF_8));
        GameProfile profile = Compat.profile(new Owner(id, owner.name(), owner.texture(), owner.signature()));
        setModel(profile, NO_MODEL);
        return profile;
    }

    /** Entrega a CPM el modelo robado, salvo que ya conozca uno de ese jugador. */
    static void offerModel(Owner owner, byte[] model) {
        if (model != null) {
            setModel(Compat.profile(owner), model);
        }
    }

    private static void setModel(GameProfile profile, byte[] model) {
        if (!available) {
            return;
        }
        try {
            Class<?> access = Class.forName("com.tom.cpm.shared.MinecraftClientAccess");
            Object loader = access.getMethod("getDefinitionLoader").invoke(access.getMethod("get").invoke(null));
            if (loader.getClass().getMethod("getModel", Object.class).invoke(loader, profile) == null) {
                loader.getClass().getMethod("setModel", Object.class, byte[].class, boolean.class).invoke(loader, profile, model, false);
            }
        } catch (InvocationTargetException e) {
            // Ha fallado CPM con este modelo en concreto: los demás pueden seguir funcionando.
            Dopplegangling.LOG.warn("CPM no ha podido cargar el modelo de {}", profile.getName(), e.getCause());
        } catch (ReflectiveOperationException | RuntimeException e) {
            available = false;
            Dopplegangling.LOG.warn("Esta versión de Customizable Player Models no es compatible: no se copiarán sus modelos", e);
        }
    }
}
