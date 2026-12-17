package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;

import java.util.Iterator;
import java.util.Map;

/** Los detalles que hacen dudar de si hay alguien más: un paso, un mensaje, una puerta. */
public final class Haunting {
    /** Cuánto hay que andar seguido, y cuánto llevar quieto, para que se oiga el paso de más. */
    private static final int WALK_TICKS = 30, STILL_TICKS = 7;
    private static final int MAX_DOORS = 8;
    /** La puerta se abre al volver, cuando todavía está lejos para verlo. */
    private static final double DOOR_AWAY = 48, DOOR_FAR = 40, DOOR_NEAR = 16;

    private Haunting() {
    }

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Haunting::listen));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player && player.getRandom().nextDouble() < Config.get().deathDoubleChance) {
                watchDeath(player);
            }
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player instanceof ServerPlayer user) {
                remember(user, hit.getBlockPos());
            }
            return InteractionResult.PASS;
        });
    }

    private static DisguiseHolder.State state(ServerPlayer player) {
        return ((DisguiseHolder) player).dopplegangling$state();
    }

    /** Se llama cada pocos segundos, con el jugador vivo y despierto. */
    static void tick(ServerPlayer player, boolean cave) {
        Config config = Config.get();
        if (cave && Doubles.happens(player, config.extraStepMinutes)) {
            state(player).stepPending = true;
        }
        if (Doubles.happens(player, config.behindMinutes)) {
            Compat.send(player, new VisionMessage(VisionMessage.BEHIND, Doubles.pick(player), 0, 0, 0));
        }
        if (Doubles.happens(player, config.joinMessageMinutes)) {
            announce(player);
        }
        doors(player);
    }

    /** El mensaje de que ha entrado alguien, con el nombre de quien lo lee. Solo le llega a esa persona. */
    public static void announce(ServerPlayer player) {
        Component name = PlayerTeam.formatNameForTeam(player.getTeam(), Component.literal(player.getGameProfile().getName()));
        player.sendSystemMessage(Component.translatable("multiplayer.player.joined", name).withStyle(ChatFormatting.YELLOW));
    }

    private static void listen(ServerPlayer player) {
        DisguiseHolder.State state = state(player);
        double dx = player.getX() - state.lastX, dz = player.getZ() - state.lastZ;
        state.lastX = player.getX();
        state.lastZ = player.getZ();
        if (dx * dx + dz * dz > 0.0025) {
            state.walked = state.still > 2 ? 1 : state.walked + 1;
            state.still = 0;
        } else if (++state.still == STILL_TICKS && state.stepPending && state.walked >= WALK_TICKS && player.onGround() && !player.isPassenger()) {
            state.stepPending = false;
            step(player);
        }
    }

    private static void step(ServerPlayer player) {
        Vec3 behind = player.position().subtract(Vec3.directionFromRotation(0, player.getYHeadRot()).scale(2.5));
        SoundType ground = player.level().getBlockState(player.getOnPos()).getSoundType();
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ground.getStepSound()), SoundSource.PLAYERS,
                behind.x, behind.y, behind.z, 0.45f, ground.getPitch() * 0.9f, player.getRandom().nextLong()));
    }

    /** Alguien de pie junto a las cosas de quien acaba de morir. */
    static void watchDeath(ServerPlayer player) {
        Vec3 spot = Doubles.find(player, 2.8, 5, true, 0, 30);
        if (spot != null) {
            Compat.send(player, new VisionMessage(VisionMessage.DEATH, Shearing.ownerOf(player), spot.x, spot.y, spot.z));
        }
    }

    /** Apunta las puertas de madera que el jugador cierra en la superficie. */
    private static void remember(ServerPlayer player, BlockPos clicked) {
        BlockState state = player.level().getBlockState(clicked);
        if (player.isSpectator() || player.level().dimension() != Level.OVERWORLD || !DoorBlock.isWoodenDoor(state)) {
            return;
        }
        long pos = (state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? clicked.below() : clicked).asLong();
        Map<Long, Boolean> doors = state(player).doors;
        doors.remove(pos);
        // Todavía está como antes del clic: si estaba abierta, la está cerrando.
        if (state.getValue(DoorBlock.OPEN)) {
            doors.put(pos, false);
            if (doors.size() > MAX_DOORS) {
                doors.remove(doors.keySet().iterator().next());
            }
        }
    }

    /** Solo de día, para que no entren monstruos en casa. */
    private static void doors(ServerPlayer player) {
        if (player.level().dimension() != Level.OVERWORLD) {
            return;
        }
        ServerLevel level = player.serverLevel();
        for (Iterator<Map.Entry<Long, Boolean>> it = state(player).doors.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Long, Boolean> door = it.next();
            BlockPos pos = BlockPos.of(door.getKey());
            double distance = Math.sqrt(pos.distToCenterSqr(player.position()));
            if (distance > DOOR_AWAY) {
                door.setValue(true);
            } else if (door.getValue() && distance <= DOOR_FAR) {
                door.setValue(false);
                if (distance >= DOOR_NEAR && level.isDay() && player.getRandom().nextDouble() < Config.get().openDoorChance && open(player, level, pos)) {
                    it.remove();
                }
            }
        }
    }

    private static boolean open(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        boolean watched = level.players().stream().anyMatch(other -> other != player && other.distanceToSqr(Vec3.atCenterOf(pos)) < DOOR_NEAR * DOOR_NEAR);
        if (watched || !DoorBlock.isWoodenDoor(state) || state.getValue(DoorBlock.OPEN) || state.getValue(DoorBlock.POWERED)) {
            return false;
        }
        ((DoorBlock) state.getBlock()).setOpen(null, level, state, pos, true);
        return true;
    }
}
