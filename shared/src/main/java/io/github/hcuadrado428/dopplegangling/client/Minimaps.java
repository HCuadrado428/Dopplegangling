package io.github.hcuadrado428.dopplegangling.client;

import io.github.hcuadrado428.dopplegangling.HidingMaskItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Oculta a los enmascarados de los minimapas. En lugar de tocar el código de cada uno, mira quién está
 * pidiendo las entidades: así funciona con cualquier versión de ellos y no afecta al resto del juego.
 */
public final class Minimaps {
    private static final String[] PACKAGES = {"xaero.", "journeymap.", "com.mamiyaotaru.voxelmap."};
    /** Llamadas que se miran hacia atrás: las de este mod, la del juego y unas pocas del minimapa. */
    private static final int DEPTH = 8;
    private static final StackWalker WALKER = StackWalker.getInstance();

    private Minimaps() {
    }

    /** Uno mismo y su pareja de dúo se siguen viendo en el mapa. */
    public static boolean hides(Entity entity) {
        Player viewer = Minecraft.getInstance().player;
        return entity != viewer && HidingMaskItem.hides(entity, viewer);
    }

    public static boolean hidesAny(List<? extends Entity> players) {
        for (Entity player : players) {
            if (hides(player)) {
                return true;
            }
        }
        return false;
    }

    public static <T extends Entity> List<T> visible(Iterable<T> entities) {
        List<T> visible = new ArrayList<>();
        for (T entity : entities) {
            if (!hides(entity)) {
                visible.add(entity);
            }
        }
        return visible;
    }

    /** @return si quien ha llamado al juego es un minimapa */
    public static boolean isAsking() {
        return WALKER.walk(calls -> calls.limit(DEPTH).anyMatch(call -> isMinimap(call.getClassName())));
    }

    private static boolean isMinimap(String name) {
        for (String start : PACKAGES) {
            if (name.startsWith(start)) {
                return true;
            }
        }
        return false;
    }
}
