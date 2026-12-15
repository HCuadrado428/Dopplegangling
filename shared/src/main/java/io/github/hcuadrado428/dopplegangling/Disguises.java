package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import io.github.hcuadrado428.dopplegangling.core.Rules;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.UUID;
import java.util.function.Function;

/**
 * Quién va disfrazado de quién. La duración la lleva el efecto de poción, así que la leche,
 * la muerte y la desconexión funcionan igual que con cualquier otra poción.
 */
public final class Disguises {
    private static final int CHECK_EVERY = 4;
    private static final int HEARTBEAT_EVERY = 24;

    /** El cliente pone aquí su propia consulta al arrancar. */
    public static Function<UUID, Owner> clientLookup = id -> null;
    /** Activo mientras se envía un mensaje de chat con el nombre real. */
    private static boolean realNames;

    private Disguises() {
    }

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Disguises::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.player, server));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                stop(player);
            }
        });
        ServerPlayerEvents.COPY_FROM.register((old, fresh, alive) -> {
            if (alive) {
                holder(fresh).dopplegangling$setOwner(get(old));
                holder(fresh).dopplegangling$setDistortion(holder(old).dopplegangling$getDistortion());
            }
        });
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            Owner owner = get(sender);
            if (owner != null) {
                Dopplegangling.LOG.info("El mensaje anterior de {} lo ha escrito {}", owner.name(), realName(sender));
            }
        });
    }

    private static DisguiseHolder holder(Player player) {
        return (DisguiseHolder) player;
    }

    private static String realName(ServerPlayer player) {
        return player.getGameProfile().getName();
    }

    /** @return la identidad que imita el jugador, o {@code null}. Vale para el servidor y para el cliente. */
    public static Owner get(Player player) {
        return player.level().isClientSide ? clientLookup.apply(player.getUUID()) : holder(player).dopplegangling$getOwner();
    }

    public static void start(ServerPlayer player, Owner owner, int ticks) {
        if (owner.id().equals(player.getUUID())) {
            return;
        }
        holder(player).dopplegangling$setOwner(owner);
        holder(player).dopplegangling$setDistortion(0);
        Compat.setEffect(player, ticks);
        Dopplegangling.LOG.info("{} se ha disfrazado de {}", realName(player), owner.name());
        broadcast(player.server, message(player));
        updateTab(player);
    }

    public static void stop(ServerPlayer player) {
        Owner owner = get(player);
        if (owner == null) {
            return;
        }
        holder(player).dopplegangling$setOwner(null);
        holder(player).dopplegangling$setDistortion(0);
        Compat.removeEffect(player);
        Dopplegangling.LOG.info("{} ya no va disfrazado de {}", realName(player), owner.name());
        broadcast(player.server, new SyncMessage(player.getUUID(), null, null, false, SyncMessage.END));
        updateTab(player);
    }

    private static SyncMessage message(ServerPlayer player) {
        Owner owner = get(player);
        return new SyncMessage(player.getUUID(), owner, ModelStore.get(player.server, owner.model()), Config.get().changeTabList, holder(player).dopplegangling$getDistortion());
    }

    private static void broadcast(MinecraftServer server, SyncMessage message) {
        for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
            Compat.send(viewer, message);
        }
    }

    private static void updateTab(ServerPlayer player) {
        player.server.getPlayerList().broadcastAll(
                new ClientboundPlayerInfoUpdatePacket(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME, player));
    }

    private static void onJoin(ServerPlayer joined, MinecraftServer server) {
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other != joined && get(other) != null) {
                Compat.send(joined, message(other));
            }
        }
        if (get(joined) != null) {
            Dopplegangling.LOG.info("{} entra disfrazado de {}", realName(joined), get(joined).name());
            broadcast(server, message(joined));
        }
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (now % CHECK_EVERY != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Owner owner = get(player);
            if (owner == null) {
                continue;
            }
            if (!Compat.hasEffect(player)) {
                stop(player);
                continue;
            }
            update(player, distortion(player, server.getPlayerList().getPlayer(owner.id())));
            if (now % HEARTBEAT_EVERY == 0 && Rules.stage(holder(player).dopplegangling$getDistortion()) == 3) {
                play(player, SoundEvents.WARDEN_HEARTBEAT, 1.5f, 1);
            }
        }
    }

    /** Distorsión que le toca a un disfrazado según dónde esté el original ({@code null} si no está conectado). */
    public static float distortion(ServerPlayer player, ServerPlayer original) {
        if (original == null || original.level() != player.level() || original.isSpectator() || !original.isAlive()) {
            return 0;
        }
        Config config = Config.get();
        return Rules.distortion(player.distanceTo(original), config.flickerDistance, config.warpDistance, config.monsterDistance);
    }

    private static void update(ServerPlayer player, float distortion) {
        float before = holder(player).dopplegangling$getDistortion();
        if (Math.abs(before - distortion) < 0.03f && (distortion == 0) == (before == 0)) {
            return;
        }
        holder(player).dopplegangling$setDistortion(distortion);
        broadcast(player.server, new SyncMessage(player.getUUID(), null, null, false, distortion));
        int stage = Rules.stage(distortion);
        if (stage > Rules.stage(before)) {
            switch (stage) {
                case 1 -> play(player, SoundEvents.SCULK_CLICKING, 0.8f, 0.7f);
                case 2 -> play(player, SoundEvents.ENDERMAN_STARE, 0.6f, 0.6f);
                default -> play(player, SoundEvents.ENDERMAN_SCREAM, 1.2f, 0.5f);
            }
        }
    }

    private static void play(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** Nombre que ven los demás, o {@code null} para dejar el de siempre. */
    public static Component displayName(Player player) {
        Owner owner = realNames ? null : get(player);
        if (owner == null) {
            return null;
        }
        MutableComponent name = teamName(owner, player.level().getScoreboard());
        return name.withStyle(style -> style
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/tell " + owner.name() + " "))
                .withInsertion(owner.name()));
    }

    /** Nombre en la lista de jugadores, o {@code null} para dejar el de siempre. */
    public static Component tabName(ServerPlayer player) {
        Owner owner = Config.get().changeTabList ? get(player) : null;
        return owner == null ? null : teamName(owner, player.level().getScoreboard());
    }

    private static MutableComponent teamName(Owner owner, Scoreboard scoreboard) {
        return PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(owner.name()), Component.literal(owner.name()));
    }

    public static void beginChat() {
        realNames = !Config.get().changeChatName;
    }

    public static void endChat() {
        realNames = false;
    }
}
