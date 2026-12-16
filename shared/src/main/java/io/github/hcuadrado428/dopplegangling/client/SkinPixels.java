package io.github.hcuadrado428.dopplegangling.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.hcuadrado428.dopplegangling.Dopplegangling;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Lee los píxeles de una skin, sea descargada o de las que trae el juego. */
public final class SkinPixels {
    private static final Map<ResourceLocation, int[]> FILES = new HashMap<>();

    private SkinPixels() {
    }

    static void clear() {
        FILES.clear();
    }

    /** @return 64x64 píxeles ARGB, o {@code null} si aún no están disponibles */
    static int[] get(ResourceLocation skin) {
        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(skin, null);
        if (texture instanceof PixelSource source) {
            return source.dopplegangling$getPixels();
        }
        return FILES.computeIfAbsent(skin, id -> read(id, 64, 64, 0, 0, 64));
    }

    /**
     * Lee una región de una textura del juego y la reduce si el pack de recursos es de más resolución.
     *
     * @param sheet ancho que tiene la textura original completa
     */
    static int[] read(ResourceLocation file, int width, int height, int u, int v, int sheet) {
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(file);
        if (resource.isEmpty()) {
            return null;
        }
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            return copy(image, width, height, u, v, sheet);
        } catch (IOException e) {
            Dopplegangling.LOG.warn("No se pudo leer la textura {}", file, e);
            return null;
        }
    }

    public static int[] copy(NativeImage image, int width, int height, int u, int v, int sheet) {
        int scale = Math.max(1, image.getWidth() / sheet);
        int[] out = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int px = (u + x) * scale, py = (v + y) * scale;
                out[y * width + x] = px < image.getWidth() && py < image.getHeight() ? swap(image.getPixelRGBA(px, py)) : 0;
            }
        }
        return out;
    }

    /** NativeImage guarda ABGR. La operación es su propia inversa. */
    public static int swap(int c) {
        return c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255;
    }
}
