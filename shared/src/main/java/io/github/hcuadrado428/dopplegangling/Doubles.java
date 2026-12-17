package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Lo que pasa cuando nadie se ha disfrazado: alguien que te mira desde lejos y mudas que no ha dejado nadie.
 * Pueden llevar tu skin o la de otra persona.
 */
public final class Doubles {
    private static final int CHECK_EVERY = 100;
    private static final int TRIES = 60;
    /** A menos de esta distancia no se usa la skin de alguien: se le vería dos veces. */
    private static final double TOO_CLOSE = 64;

    /** Los amigos de quien juega en este ordenador. Los pone el cliente, y solo sirven en su propio mundo. */
    public static volatile List<Owner> friends = List.of();

    private Doubles() {
    }

    static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(KnownPlayers::load);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> KnownPlayers.remember(handler.player));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % CHECK_EVERY == 0) {
                server.getPlayerList().getPlayers().forEach(Doubles::tick);
            }
        });
    }

    private static void tick(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            return;
        }
        Config config = Config.get();
        boolean cave = isCave(player);
        if ((cave || isNight(player)) && happens(player, config.doubleMinutes)) {
            appear(player);
        }
        if (cave && happens(player, config.strangeSkinMinutes)) {
            leaveSkin(player);
        }
        Haunting.tick(player, cave);
    }

    /** Cuantas más pociones ha bebido el jugador, más a menudo. @param minutes cada cuánto pasa de media, o 0 si no pasa nunca */
    static boolean happens(ServerPlayer player, double minutes) {
        int potions = Math.min(20, ((DisguiseHolder) player).dopplegangling$state().potions);
        return minutes > 0 && player.getRandom().nextDouble() < CHECK_EVERY / 1200d / minutes * (1 + potions * 0.2);
    }

    private static boolean isCave(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        return level.dimensionType().hasSkyLight() && player.getY() < level.getSeaLevel() && level.getBrightness(LightLayer.SKY, player.blockPosition()) == 0;
    }

    private static boolean isNight(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        return level.dimensionType().hasSkyLight() && level.isNight() && level.canSeeSky(player.blockPosition());
    }

    /** Aparece fuera de la vista, en un sitio que se ve al girarse. Solo lo sabe ese jugador. @return si había sitio */
    public static boolean appear(ServerPlayer player) {
        Vec3 spot = find(player, isCave(player) ? 9 : 18, isCave(player) ? 22 : 32, true, 180, 105);
        if (spot == null) {
            return false;
        }
        Compat.send(player, new VisionMessage(VisionMessage.FAR, pick(player), spot.x, spot.y, spot.z));
        return true;
    }

    /** Deja una muda donde todavía no se ve. @return si había sitio */
    public static boolean leaveSkin(ServerPlayer player) {
        Vec3 spot = find(player, 10, 26, false, 180, 105);
        if (spot == null) {
            return false;
        }
        Owner owner = pick(player);
        ShedSkin.leave(player.serverLevel(), spot, player.getRandom().nextFloat() * 360, owner);
        if (owner.id().equals(player.getUUID()) && player.getRandom().nextDouble() < Config.get().diaryChance) {
            ItemEntity diary = new ItemEntity(player.level(), spot.x, spot.y + 0.1, spot.z, Diary.of(player, player.blockPosition()), 0, 0, 0);
            diary.setUnlimitedLifetime();
            player.level().addFreshEntity(diary);
        }
        return true;
    }

    /** De quién es la skin: la mitad de las veces, del propio jugador. */
    static Owner pick(ServerPlayer player) {
        RandomSource random = player.getRandom();
        List<Owner> others = others(player);
        return others.isEmpty() || random.nextBoolean() ? Shearing.ownerOf(player) : others.get(random.nextInt(others.size()));
    }

    private static List<Owner> others(ServerPlayer player) {
        MinecraftServer server = player.server;
        List<Owner> out = KnownPlayers.all();
        if (!server.isDedicatedServer() && server.getPlayerCount() == 1) {
            out = new ArrayList<>(out);
            out.addAll(friends);
        }
        out.removeIf(owner -> {
            ServerPlayer online = server.getPlayerList().getPlayer(owner.id());
            return owner.id().equals(player.getUUID()) || online != null && online.level() == player.level() && online.distanceTo(player) < TOO_CLOSE;
        });
        return out;
    }

    /**
     * Busca un suelo cerca del jugador.
     *
     * @param sight  si tiene que haber línea de visión o no puede haberla
     * @param turn   en qué dirección, en grados desde la que mira
     * @param spread cuánto puede desviarse a cada lado
     */
    static Vec3 find(ServerPlayer player, double near, double far, boolean sight, double turn, double spread) {
        ServerLevel level = player.serverLevel();
        RandomSource random = player.getRandom();
        boolean surface = level.canSeeSky(player.blockPosition());
        for (int i = 0; i < TRIES; i++) {
            double angle = Math.toRadians(player.getYHeadRot() + turn + (random.nextDouble() * 2 - 1) * spread);
            double distance = near + random.nextDouble() * (far - near);
            int x = (int) Math.floor(player.getX() - Math.sin(angle) * distance), z = (int) Math.floor(player.getZ() + Math.cos(angle) * distance);
            if (!level.hasChunk(x >> 4, z >> 4)) {
                continue;
            }
            BlockPos feet = floor(level, x, z, player.getBlockY(), surface);
            if (feet == null) {
                continue;
            }
            Vec3 spot = Vec3.atBottomCenterOf(feet);
            boolean seen = level.clip(new ClipContext(player.getEyePosition(), spot.add(0, 1.6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
            if (seen == sight) {
                return spot;
            }
        }
        return null;
    }

    private static BlockPos floor(ServerLevel level, int x, int z, int y, boolean surface) {
        if (surface) {
            BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            return Math.abs(top.getY() - y) <= 12 && fits(level, top) ? top : null;
        }
        for (int dy = 0; dy <= 7; dy++) {
            for (int side = -1; side <= 1; side += 2) {
                BlockPos pos = new BlockPos(x, y + dy * side, z);
                if (fits(level, pos)) {
                    return pos;
                }
            }
        }
        return null;
    }

    private static boolean fits(ServerLevel level, BlockPos feet) {
        return free(level, feet) && free(level, feet.above()) && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP);
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty();
    }
}
