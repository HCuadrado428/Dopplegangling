package io.github.hcuadrado428.dopplegangling.client.cpm;

import com.mojang.authlib.GameProfile;
import io.github.hcuadrado428.dopplegangling.Dopplegangling;
import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.client.ClientDisguises;
import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Hace que Customizable Player Models dibuje a un impostor con el modelo del original.
 *
 * <p>CPM guarda un jugador por perfil, con su modelo y sus animaciones. Si se le diera el perfil del original, los dos
 * harían los mismos gestos, así que cada impostor usa una copia del perfil que CPM guarda aparte.
 */
public final class CpmClient {
    /** Si un jugador tiene modelo. */
    public enum Status {NONE, LOADING, READY}

    private static boolean warned;
    /** Con qué nombre guarda CPM a los jugadores normales. */
    private static final String PLAYER = "player";
    private static boolean available = FabricLoader.getInstance().isModLoaded("cpm");

    private record Copy(Owner owner, GameProfile source, GameProfile profile) {
    }

    /** La copia que usa cada impostor. */
    private static final Map<String, Copy> COPIES = new HashMap<>();
    /** Con qué nombre guarda CPM cada copia. Se buscan por identidad: por lo demás son iguales que el original. */
    private static final Map<GameProfile, String> NAMES = new IdentityHashMap<>();
    /** Los perfiles de quienes no están conectados. */
    private static final Map<Owner, GameProfile> BUILT = new HashMap<>();
    /** El disfraz del jugador de este cliente que ya se ha vestido como el original. */
    private static Owner dressed;
    private static boolean disguised;

    private CpmClient() {
    }

    public static void clear() {
        COPIES.clear();
        NAMES.clear();
        BUILT.clear();
        CpmTextures.clear();
        dressed = null;
        disguised = false;
    }

    static boolean isAvailable() {
        return available;
    }

    /** Deja de usar CPM si esta versión no es como se esperaba. Un fallo suelto de CPM con un modelo solo se apunta. */
    static void fail(ReflectiveOperationException e) {
        if (e instanceof InvocationTargetException) {
            if (!warned) {
                warned = true;
                Dopplegangling.LOG.warn("CPM ha fallado con un modelo", e.getCause());
            }
        } else if (available) {
            available = false;
            Dopplegangling.LOG.warn("Esta versión de Customizable Player Models no es compatible: no se copiarán sus modelos", e);
        }
    }

    static Object access() throws ReflectiveOperationException {
        return Reflect.callStatic(Reflect.type("cpm.shared.MinecraftClientAccess"), "get");
    }

    private static Object loader() throws ReflectiveOperationException {
        return Reflect.call(access(), "getDefinitionLoader");
    }

    /** @return el perfil con el que CPM debe dibujar a este jugador, o {@code null} si se le ve como es */
    public static GameProfile profileFor(UUID player) {
        Owner owner = available ? ClientDisguises.shownOwner(player) : null;
        return owner == null ? null : copy(player.toString(), owner);
    }

    /** Una copia del perfil del original para un uso concreto. */
    static GameProfile copy(String use, Owner owner) {
        GameProfile source = original(owner);
        Copy copy = COPIES.get(use);
        if (copy == null || copy.source != source || !copy.owner.equals(owner)) {
            if (copy != null) {
                NAMES.remove(copy.profile);
            }
            GameProfile profile = new GameProfile(source.getId(), source.getName());
            profile.getProperties().putAll(source.getProperties());
            copy = new Copy(owner, source, profile);
            COPIES.put(use, copy);
            NAMES.put(profile, PLAYER + "@" + use);
        }
        return copy.profile;
    }

    /** @return con qué nombre debe guardar CPM este perfil */
    public static String nameFor(Object profile, String name) {
        String own = PLAYER.equals(name) && profile instanceof GameProfile known ? NAMES.get(known) : null;
        return own == null ? name : own;
    }

    /** Si el original está conectado se usa su perfil actual, que es el que CPM ya tiene cargado. */
    private static GameProfile original(Owner owner) {
        GameProfile online = online(owner.id());
        return online != null ? online : BUILT.computeIfAbsent(owner, Compat::profile);
    }

    private static GameProfile online(UUID id) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(id);
        return info == null ? null : info.getProfile();
    }

    /** Lo que CPM sabe de un perfil: su modelo, sus animaciones... Empieza a cargarlo si hace falta. */
    static Object player(GameProfile profile) throws ReflectiveOperationException {
        // Es nulo hasta que CPM termina de arrancar.
        return access() == null ? null : Reflect.call(loader(), "loadPlayer", profile, PLAYER);
    }

    /** @return el modelo ya cargado de un perfil, o {@code null} */
    static Object model(GameProfile profile) {
        if (!available || profile == null) {
            return null;
        }
        try {
            Object player = player(profile);
            return player == null ? null : Reflect.call(player, "getModelDefinition");
        } catch (ReflectiveOperationException e) {
            fail(e);
            return null;
        }
    }

    /** El modelo con el que se ve ahora a un jugador, vaya disfrazado o no. */
    static Object modelOf(Player player) {
        if (!available) {
            return null;
        }
        GameProfile disguise = profileFor(player.getUUID());
        GameProfile online = disguise == null ? online(player.getUUID()) : null;
        return model(disguise != null ? disguise : online != null ? online : player.getGameProfile());
    }

    static Status status(GameProfile profile) {
        if (!available || profile == null) {
            return Status.NONE;
        }
        if (model(profile) != null) {
            return Status.READY;
        }
        try {
            Object player = player(profile);
            Object model = player == null ? null : Reflect.call(player, "getModelDefinition0");
            if (model != null) {
                String state = Reflect.call(model, "getResolveState").toString();
                return state.equals("NEW") || state.equals("RESOLVING") ? Status.LOADING : Status.NONE;
            }
            Object future = player == null ? null : Reflect.call(player, "getDefinitionFuture");
            return future instanceof CompletableFuture<?> f && !f.isDone() ? Status.LOADING : Status.NONE;
        } catch (ReflectiveOperationException e) {
            fail(e);
            return Status.NONE;
        }
    }

    /** Si una identidad tiene modelo. {@code null} es la del propio jugador sin disfraz. */
    public static Status status(UUID player, Owner owner) {
        if (!available) {
            return Status.NONE;
        }
        // Con el mismo uso que al dibujarlo, para que CPM lo cargue una sola vez.
        return status(owner == null ? online(player) : copy(player.toString(), owner));
    }

    static Object modelOf(Owner owner) {
        return model(original(owner));
    }

    public static boolean hasModel(Owner owner) {
        return status(owner) == Status.READY;
    }

    static Status status(Owner owner) {
        return available ? status(original(owner)) : Status.NONE;
    }

    /** Entrega a CPM el modelo robado, salvo que ya conozca uno de ese jugador. */
    public static void offerModel(Owner owner, byte[] model) {
        if (model == null || !available) {
            return;
        }
        GameProfile profile = Compat.profile(owner);
        try {
            Object loader = loader();
            if (Reflect.call(loader, "getModel", profile) == null) {
                Reflect.call(loader, "setModel", profile, model, false);
            }
        } catch (InvocationTargetException e) {
            // Ha fallado CPM con este modelo en concreto: los demás pueden seguir funcionando.
            Dopplegangling.LOG.warn("CPM no ha podido cargar el modelo de {}", profile.getName(), e.getCause());
        } catch (ReflectiveOperationException e) {
            fail(e);
        }
    }

    /** Mantiene al día lo que CPM no hace solo cuando quien se disfraza es el jugador de este cliente. */
    public static void tick(Minecraft client) {
        LocalPlayer self = client.player;
        if (!available || self == null) {
            return;
        }
        Owner owner = ClientDisguises.owner(self.getUUID());
        try {
            if (owner == null) {
                if (disguised && online(self.getUUID()) != null) {
                    // CPM no repite a qué avisos se suscribe un modelo que ya los pidió, y el disfraz los ha cambiado.
                    Object own = Reflect.call(loader(), "getLoadedPlayer", online(self.getUUID()));
                    if (own != null) {
                        Reflect.set(own, "sentEventSubs", false);
                    }
                }
                disguised = false;
                dressed = null;
            } else {
                disguised = true;
                if (!owner.equals(dressed) && dress(self, owner)) {
                    dressed = owner;
                }
            }
        } catch (ReflectiveOperationException e) {
            fail(e);
        }
    }

    /** Copia las partes del modelo que el original lleva activadas, como la ropa. @return si ya no hay nada que esperar */
    private static boolean dress(LocalPlayer self, Owner owner) throws ReflectiveOperationException {
        Object model = model(copy(self.getUUID().toString(), owner));
        if (model == null) {
            return false;
        }
        Object engine = Reflect.call(Reflect.call(access(), "getPlayerRenderManager"), "getAnimationEngine");
        if (Reflect.get(engine, "lastDetails") != Reflect.call(Reflect.call(model, "getAnimations"), "getParams")) {
            return false;
        }
        Object original = Reflect.call(loader(), "getLoadedPlayer", original(owner));
        byte[] worn = original == null ? null : (byte[]) Reflect.get(Reflect.get(original, "persistentState"), "gestureData");
        byte[] own = (byte[]) Reflect.get(engine, "gestureData");
        if (worn != null && own != null && worn.length == own.length) {
            byte[] copy = Arrays.copyOf(worn, worn.length);
            // Los dos primeros son el gesto que está haciendo, no lo que lleva puesto.
            System.arraycopy(own, 0, copy, 0, Math.min(2, own.length));
            Reflect.set(engine, "gestureData", copy);
            Reflect.set(engine, "gesturesChanged", true);
        }
        return true;
    }
}
