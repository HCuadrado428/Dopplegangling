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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Quién va disfrazado de quién, con una poción o con una máscara. La máscara tiene prioridad.
 * La duración de la poción la lleva su efecto, así que la leche, la muerte y la desconexión
 * funcionan igual que con cualquier otra.
 */
public final class Disguises {
    private static final int CHECK_EVERY = 4;
    private static final int HEARTBEAT_EVERY = 24;
    /** Cuándo empieza a notarse que la poción se acaba. */
    private static final int ENDING_TICKS = 200;

    /** El cliente pone aquí su propia consulta al arrancar. */
    public static Function<UUID, Owner> clientLookup = id -> null;
    /** El nombre roto que se dibuja sobre la cabeza, o {@code null}. Lo pone el cliente. */
    public static BiFunction<UUID, Owner, MutableComponent> clientName = (id, owner) -> null;
    /** Activo mientras se envía un mensaje de chat con el nombre real. */
    private static boolean realNames;
    /** Quien ha muerto, mientras se escribe su mensaje de muerte. */
    private static Entity dying;

    private Disguises() {
    }

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Disguises::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.player, server));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                if (source.getEntity() instanceof ServerPlayer killer && killer != player) {
                    onKill(killer, player);
                }
                Duo.onDeath(player);
                stop(player);
            }
        });
        ServerPlayerEvents.COPY_FROM.register((old, fresh, alive) -> {
            state(fresh).keep(state(old));
            if (alive) {
                state(fresh).copy(state(old));
            }
        });
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            Owner owner = get(sender);
            if (owner != null) {
                Dopplegangling.LOG.info("El mensaje anterior de {} lo ha escrito {}", owner.name(), realName(sender));
                if (sender.server.getPlayerList().getPlayer(owner.id()) != null) {
                    Awards.grant(sender, "speak_of_the_devil");
                }
            }
        });
    }

    private static void onKill(ServerPlayer killer, ServerPlayer victim) {
        if (isMonsterFor(killer, victim)) {
            Awards.grant(killer, "only_one");
        }
        if (HidingMaskItem.hides(killer)) {
            Dopplegangling.LOG.info("A {} lo ha matado {}, que llevaba una careta", realName(victim), realName(killer));
            Awards.grant(killer, "saw_nothing");
        }
    }

    private static DisguiseHolder.State state(Player player) {
        return ((DisguiseHolder) player).dopplegangling$state();
    }

    private static String realName(ServerPlayer player) {
        return player.getGameProfile().getName();
    }

    /** @return la identidad que imita el jugador, o {@code null}. Vale para el servidor y para el cliente. */
    public static Owner get(Player player) {
        return player.level().isClientSide ? clientLookup.apply(player.getUUID()) : state(player).owner;
    }

    /** La identidad de la poción que sigue haciendo efecto, para guardarla con el jugador. */
    public static Owner potion(Player player) {
        return state(player).potion;
    }

    /** Recupera el disfraz al cargar a un jugador, antes de que se anuncie su entrada. */
    public static void load(Player player, Owner potion) {
        state(player).potion = potion;
        state(player).owner = wanted(player);
    }

    /** El disfraz que corresponde a lo que el jugador lleva puesto y ha bebido. */
    private static Owner wanted(Player player) {
        Owner mask = MaskItem.worn(player);
        if (mask != null) {
            return mask;
        }
        return Compat.hasEffect(player) ? state(player).potion : null;
    }

    /** Bebe una poción. */
    public static void start(ServerPlayer player, Owner owner, int ticks) {
        if (owner.id().equals(player.getUUID())) {
            return;
        }
        state(player).potion = owner;
        state(player).potions++;
        Compat.setEffect(player, ticks);
        if (state(player).exposedUntil == 0) {
            show(player, wanted(player));
        }
    }

    /** Termina cualquier disfraz. Una máscara que siga puesta volverá a actuar cuando el jugador reaparezca. */
    public static void stop(ServerPlayer player) {
        state(player).potion = null;
        state(player).exposedUntil = 0;
        Compat.removeEffect(player);
        show(player, null);
    }

    private static void show(ServerPlayer player, Owner owner) {
        DisguiseHolder.State state = state(player);
        if (Objects.equals(state.owner, owner)) {
            return;
        }
        Owner before = state.owner;
        if (before != null) {
            ShedSkin.drop(player, before);
        }
        state.owner = owner;
        state.distortion = 0;
        state.encounter = false;
        state.ending = 0;
        if (owner == null) {
            Dopplegangling.LOG.info("{} ya no va disfrazado de {}", realName(player), before.name());
            broadcast(player.server, new SyncMessage(player.getUUID(), null, null, false, SyncMessage.END));
        } else {
            Dopplegangling.LOG.info("{} se ha disfrazado de {}", realName(player), owner.name());
            play(player, SoundEvents.SLIME_SQUISH, 1, 0.5f);
            broadcast(player.server, message(player, true));
        }
        updateTab(player);
    }

    private static SyncMessage message(ServerPlayer player, boolean fresh) {
        Owner owner = get(player);
        return new SyncMessage(player.getUUID(), owner, ModelStore.get(player.server, owner.model()), Config.get().changeTabList, state(player).distortion, fresh, state(player).ending);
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
                Compat.send(joined, message(other, false));
            }
        }
        if (get(joined) != null) {
            Dopplegangling.LOG.info("{} entra disfrazado de {}", realName(joined), get(joined).name());
            broadcast(server, message(joined, false));
        }
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (now % CHECK_EVERY != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isAlive()) {
                tick(player, now);
                HidingMaskItem.tick(player);
                Shearing.tick(player);
                Duo.tick(player, now);
            }
        }
    }

    private static void tick(ServerPlayer player, int now) {
        DisguiseHolder.State state = state(player);
        if (state.potion != null && !Compat.hasEffect(player)) {
            state.potion = null;
        }
        if (state.exposedUntil != 0) {
            if (now < state.exposedUntil) {
                heartbeat(player, now);
                return;
            }
            state.exposedUntil = 0;
        }
        show(player, wanted(player));
        if (state.owner == null) {
            return;
        }
        ServerPlayer original = player.server.getPlayerList().getPlayer(state.owner.id());
        Pets.tick(player, state.owner, now);
        if (original != null && swapped(player, original)) {
            Awards.grant(player, "role_swap");
        }
        if (MaskItem.worn(player) != null) {
            state.ending = 0;
            update(player, 0);
            wear(player, original, now);
        } else {
            state.encounter = false;
            drip(player);
            update(player, distortion(player, original));
            if (Rules.stage(state.distortion) == 3) {
                Awards.grant(player, "face_to_face");
            }
        }
        heartbeat(player, now);
    }

    /** En los últimos segundos de la poción la piel gotea. Beber otra lo arregla. */
    private static void drip(ServerPlayer player) {
        DisguiseHolder.State state = state(player);
        int left = Compat.effectTicks(player);
        boolean before = state.ending > 0, ending = left > 0 && left <= ENDING_TICKS;
        state.ending = ending ? left : 0;
        if (ending != before) {
            broadcast(player.server, new SyncMessage(player.getUUID(), null, null, false, state.distortion, false, state.ending));
            if (ending) {
                play(player, SoundEvents.SLIME_SQUISH_SMALL, 0.6f, 0.5f);
            }
        }
    }

    private static void heartbeat(ServerPlayer player, int now) {
        if (now % HEARTBEAT_EVERY == 0 && Rules.stage(state(player).distortion) == 3) {
            play(player, SoundEvents.WARDEN_HEARTBEAT, 1.5f, 1);
        }
    }

    /** Cada encuentro con el original gasta un punto de la máscara. El último la rompe. */
    private static void wear(ServerPlayer player, ServerPlayer original, int now) {
        Config config = Config.get();
        DisguiseHolder.State state = state(player);
        double distance = canMeet(player, original) ? player.distanceTo(original) : Double.MAX_VALUE;
        if (state.encounter) {
            state.encounter = distance <= config.maskResetDistance;
            return;
        }
        if (distance > config.maskEncounterDistance) {
            return;
        }
        state.encounter = true;
        int left = MaskItem.wear(player);
        if (left > 0) {
            // Solo lo nota quien la lleva.
            player.playNotifySound(SoundEvents.TURTLE_EGG_CRACK, SoundSource.PLAYERS, 1, 0.7f);
            player.displayClientMessage(Component.translatable("message.dopplegangling.mask_cracks", left), true);
            return;
        }
        Dopplegangling.LOG.info("A {} se le ha roto la máscara de {}", realName(player), state.owner.name());
        play(player, SoundEvents.ITEM_BREAK, 1, 0.6f);
        Awards.grant(player, "show_is_over");
        if (config.maskExposedSeconds > 0) {
            state.exposedUntil = now + config.maskExposedSeconds * 20;
            update(player, 3);
        }
    }

    private static boolean canMeet(ServerPlayer player, ServerPlayer original) {
        return original != null && original.level() == player.level() && !original.isSpectator() && original.isAlive() && !swapped(player, original);
    }

    /** Si cada uno va disfrazado del otro. Entonces ninguno reconoce al impostor. */
    private static boolean swapped(ServerPlayer player, ServerPlayer original) {
        Owner other = state(original).owner;
        return other != null && other.id().equals(player.getUUID());
    }

    /** Daño que hace un jugador, mayor si ataca al original convertido en monstruo por una poción. */
    public static float damage(Player victim, Entity attacker, float amount) {
        if (!(attacker instanceof ServerPlayer player) || !(victim instanceof ServerPlayer)) {
            return amount;
        }
        return isMonsterFor(player, victim) ? amount * Config.get().monsterDamageMultiplier : amount;
    }

    /** Si una poción ha convertido al jugador en monstruo y tiene delante al original. */
    private static boolean isMonsterFor(ServerPlayer player, Player original) {
        DisguiseHolder.State state = state(player);
        boolean monster = state.exposedUntil == 0 && MaskItem.worn(player) == null && state.owner != null && Rules.stage(state.distortion) == 3;
        return monster && state.owner.id().equals(original.getUUID());
    }

    /** Distorsión que le toca a un disfrazado según dónde esté el original ({@code null} si no está conectado). */
    public static float distortion(ServerPlayer player, ServerPlayer original) {
        if (!canMeet(player, original)) {
            return 0;
        }
        Config config = Config.get();
        return Rules.distortion(player.distanceTo(original), config.flickerDistance, config.warpDistance, config.monsterDistance);
    }

    private static void update(ServerPlayer player, float distortion) {
        float before = state(player).distortion;
        if (Math.abs(before - distortion) < 0.03f && (distortion == 0) == (before == 0)) {
            return;
        }
        state(player).distortion = distortion;
        broadcast(player.server, new SyncMessage(player.getUUID(), null, null, false, distortion, false, state(player).ending));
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
        if (dying != null && dying != player && HidingMaskItem.hides(player)) {
            return Component.translatable("message.dopplegangling.someone");
        }
        Owner owner = realNames ? null : get(player);
        if (owner == null) {
            return null;
        }
        MutableComponent broken = player.level().isClientSide ? clientName.apply(player.getUUID(), owner) : null;
        MutableComponent name = teamName(owner, broken == null ? Component.literal(owner.name()) : broken, player.level().getScoreboard());
        return name.withStyle(style -> style
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/tell " + owner.name() + " "))
                .withInsertion(owner.name()));
    }

    /** Nombre en la lista de jugadores, o {@code null} para dejar el de siempre. */
    public static Component tabName(ServerPlayer player) {
        Owner owner = Config.get().changeTabList ? get(player) : null;
        return owner == null ? null : teamName(owner, Component.literal(owner.name()), player.level().getScoreboard());
    }

    private static MutableComponent teamName(Owner owner, Component name, Scoreboard scoreboard) {
        return PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(owner.name()), name);
    }

    public static void beginDeathMessage(Entity dead) {
        dying = dead.level().isClientSide ? null : dead;
    }

    public static void endDeathMessage() {
        dying = null;
    }

    public static void beginChat() {
        realNames = !Config.get().changeChatName;
    }

    public static void endChat() {
        realNames = false;
    }
}
