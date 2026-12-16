package io.github.hcuadrado428.dopplegangling.client;

import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.client.cpm.CpmHead;
import io.github.hcuadrado428.dopplegangling.compat.ClientCompat;
import io.github.hcuadrado428.dopplegangling.compat.Compat;
import io.github.hcuadrado428.dopplegangling.core.MaskIcon;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * El icono de la máscara, con la cara de la persona copiada. Cada píxel del modelo tiene su propio tinte: el número de
 * desgaste por 256 más su posición. Mientras no se conoce la skin se ve la de Steve.
 */
final class MaskTints {
    private static final String[] SHEETS = {"mask", "mask_cracked", "mask_broken"};
    private static final int PIXELS = MaskIcon.SIZE * MaskIcon.SIZE;
    private static final long FRAME_MILLIS = 50;

    private static final Map<Object, int[][]> CACHE = new HashMap<>();
    private static int[][] steve;
    // El juego pregunta píxel a píxel: se recuerda el último objeto para no releer sus datos cada vez.
    private static ItemStack lastStack;
    private static long lastFrame;
    private static int[][] last;

    private MaskTints() {
    }

    static void clear() {
        CACHE.clear();
        steve = null;
        lastStack = null;
        last = null;
    }

    static int color(ItemStack stack, int index) {
        if (index < 0 || index >= SHEETS.length * PIXELS) {
            return -1;
        }
        long frame = Util.getMillis() / FRAME_MILLIS;
        if (stack != lastStack || frame != lastFrame || last == null) {
            lastStack = stack;
            lastFrame = frame;
            last = find(Compat.getOwner(stack));
        }
        return last[index / PIXELS][index % PIXELS];
    }

    private static int[][] find(Owner owner) {
        if (steve == null) {
            steve = new int[SHEETS.length][];
            for (int i = 0; i < SHEETS.length; i++) {
                int[] sheet = SkinPixels.read(Compat.id("textures/item/" + SHEETS[i] + ".png"), MaskIcon.SIZE, MaskIcon.SIZE, 0, 0, MaskIcon.SIZE);
                steve[i] = sheet == null ? new int[PIXELS] : sheet;
            }
        }
        if (owner == null) {
            return steve;
        }
        int[][] known = CACHE.get(owner);
        if (known != null) {
            return known;
        }
        int[] head = CpmHead.skin(owner);
        if (head != null) {
            return remember(owner, head);
        }
        ResourceLocation skin = ClientCompat.skinTexture(owner);
        known = CACHE.get(skin);
        if (known != null) {
            return known;
        }
        int[] pixels = SkinPixels.get(skin);
        return pixels == null ? steve : remember(skin, pixels);
    }

    private static int[][] remember(Object key, int[] skin) {
        int[][] icons = new int[SHEETS.length][];
        for (int i = 0; i < SHEETS.length; i++) {
            icons[i] = MaskIcon.draw(skin, steve[0], steve[i]);
        }
        CACHE.put(key, icons);
        return icons;
    }
}
