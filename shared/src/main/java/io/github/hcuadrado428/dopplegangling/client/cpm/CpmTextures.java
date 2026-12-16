package io.github.hcuadrado428.dopplegangling.client.cpm;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.hcuadrado428.dopplegangling.client.SkinPixels;
import io.github.hcuadrado428.dopplegangling.compat.Compat;
import io.github.hcuadrado428.dopplegangling.core.Rot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.WeakHashMap;

/** Las texturas de los modelos, podridas. */
public final class CpmTextures {
    private static final int LEVELS = 6;
    /** Las más grandes se dejan como están, para no parar el juego. */
    private static final int MAX_PIXELS = 1024 * 1024;
    private static final Map<Object, ResourceLocation[]> ROTTEN = new WeakHashMap<>();
    private static int counter;

    private CpmTextures() {
    }

    static void clear() {
        for (ResourceLocation[] levels : ROTTEN.values()) {
            for (ResourceLocation level : levels) {
                if (level != null) {
                    Minecraft.getInstance().getTextureManager().release(level);
                }
            }
        }
        ROTTEN.clear();
    }

    /** CPM acaba de elegir la textura de un modelo. */
    public static void replace(Object chosen, Object provider) {
        int level = Math.round(CpmWarp.rot() * LEVELS);
        if (level == 0) {
            return;
        }
        try {
            ResourceLocation texture = rotten(provider, Math.min(level, LEVELS));
            if (texture != null) {
                Reflect.call(chosen, "setTexture", texture);
            }
        } catch (ReflectiveOperationException e) {
            CpmClient.fail(e);
        }
    }

    private static ResourceLocation rotten(Object provider, int level) throws ReflectiveOperationException {
        ResourceLocation[] levels = ROTTEN.computeIfAbsent(provider, key -> new ResourceLocation[LEVELS + 1]);
        if (levels[level] == null) {
            Object image = Reflect.call(provider, "getImage");
            int[] pixels = image == null ? null : (int[]) Reflect.call(image, "getData");
            if (pixels == null || pixels.length > MAX_PIXELS) {
                return null;
            }
            int width = (int) Reflect.call(image, "getWidth");
            int[] rotten = Rot.apply(pixels, width, pixels.length / width, (float) level / LEVELS);
            NativeImage copy = new NativeImage(width, pixels.length / width, false);
            for (int i = 0; i < rotten.length; i++) {
                copy.setPixelRGBA(i % width, i / width, SkinPixels.swap(rotten[i]));
            }
            levels[level] = Compat.id("rotten/" + counter++);
            Minecraft.getInstance().getTextureManager().register(levels[level], new DynamicTexture(copy));
        }
        return levels[level];
    }
}
