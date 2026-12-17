package io.github.hcuadrado428.dopplegangling.client;

import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.client.cpm.CpmHead;
import io.github.hcuadrado428.dopplegangling.compat.ClientCompat;
import io.github.hcuadrado428.dopplegangling.compat.Compat;
import io.github.hcuadrado428.dopplegangling.core.HairColors;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/** Colores del mechón y de la poción. Se calculan una vez por skin. */
public final class HairTints {
    private static final long CYCLE_MILLIS = 8000;
    private static final long FRAME_MILLIS = 50;
    private static final int[] UNKNOWN = HairColors.unknown();
    private static final int[] UNKNOWN_LIQUID = {0xFFA0A0A0};

    private record Tints(int[] lock, int[] liquid) {
    }

    private static final Tints NONE = new Tints(UNKNOWN, UNKNOWN_LIQUID);
    private static final Map<ResourceLocation, Tints> CACHE = new HashMap<>();
    /** Los de quienes tienen un modelo con su propia cabeza. */
    private static final Map<Owner, Tints> MODELS = new HashMap<>();
    // El juego pregunta el color cara a cara: se recuerda el último objeto para no releer sus datos cada vez.
    private static ItemStack lastStack;
    private static long lastFrame;
    private static Tints last = NONE;

    private HairTints() {
    }

    static void clear() {
        CACHE.clear();
        MODELS.clear();
        lastStack = null;
        last = NONE;
    }

    static int hair(ItemStack stack, int index) {
        int[] colors = tints(stack).lock;
        return index >= 0 && index < colors.length ? colors[index] : -1;
    }

    /** Los pelos que quedan en unas tijeras. La capa 0 son las propias tijeras. */
    static int shears(ItemStack stack, int index) {
        return index == 0 ? -1 : strand(stack, index == 1 ? 3 : 20);
    }

    /** Un color cualquiera del mechón, para las partículas. */
    public static int strand(ItemStack stack, int pick) {
        int[] colors = tints(stack).lock;
        return colors[pick % colors.length];
    }

    static int potion(ItemStack stack, int index) {
        return index == 0 ? HairColors.cycle(tints(stack).liquid, Util.getMillis() % CYCLE_MILLIS / (float) CYCLE_MILLIS) : -1;
    }

    private static Tints tints(ItemStack stack) {
        long frame = Util.getMillis() / FRAME_MILLIS;
        if (stack != lastStack || frame != lastFrame) {
            lastStack = stack;
            lastFrame = frame;
            last = find(Compat.getOwner(stack));
        }
        return last;
    }

    private static Tints find(Owner owner) {
        if (owner == null) {
            return NONE;
        }
        Tints modelled = MODELS.get(owner);
        if (modelled == null) {
            int[] head = CpmHead.skin(owner);
            if (head != null) {
                modelled = new Tints(HairColors.lock(head), HairColors.liquid(head));
                MODELS.put(owner, modelled);
            }
        }
        if (modelled != null) {
            return modelled;
        }
        ResourceLocation skin = ClientCompat.skinTexture(owner);
        Tints tints = CACHE.get(skin);
        if (tints == null) {
            int[] pixels = SkinPixels.get(skin);
            if (pixels == null) {
                return NONE;
            }
            tints = new Tints(HairColors.lock(pixels), HairColors.liquid(pixels));
            CACHE.put(skin, tints);
        }
        return tints;
    }
}
