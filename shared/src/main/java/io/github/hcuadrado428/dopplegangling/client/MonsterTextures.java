package io.github.hcuadrado428.dopplegangling.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.hcuadrado428.dopplegangling.client.cpm.CpmClient;
import io.github.hcuadrado428.dopplegangling.compat.Compat;
import io.github.hcuadrado428.dopplegangling.core.Rules;
import io.github.hcuadrado428.dopplegangling.core.SkinWarp;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Skins deformadas. Cada una se genera la primera vez que hace falta. */
public final class MonsterTextures {
    /** {@code from} es la otra skin, en los cambios de aspecto y en los disfraces que se acaban. */
    private record Key(ResourceLocation skin, ResourceLocation from, boolean slim, int stage, int variant) {
    }

    private static final int MELT = 10, SHED = 11, ENDING = 12, MELT_FRAMES = 24, ENDING_FRAMES = 12;

    private static final Map<Key, ResourceLocation> TEXTURES = new HashMap<>();
    private static SkinWarp.Assets assets;
    private static int counter;

    private MonsterTextures() {
    }

    /** Textura que debe llevar ahora un jugador disfrazado. Si no está deformado, devuelve la misma skin. */
    public static ResourceLocation of(UUID player, ResourceLocation skin, boolean slim) {
        Melt melt = ClientDisguises.melt(player);
        if (melt != null) {
            if (!melt.isStarted() && !start(player, skin, melt)) {
                return melt.from;
            }
            if (melt.isPuddle()) {
                return melt.showsOld() ? melt.from : skin;
            }
            return texture(new Key(skin, melt.from, slim, MELT, (int) (melt.progress() * MELT_FRAMES)));
        }
        float distortion = ClientDisguises.distortion(player, 1);
        int variant = variant(player, distortion);
        float ending = variant < 0 ? ClientDisguises.ending(player) : 0;
        if (ending > 0) {
            ResourceLocation real = ClientDisguises.realSkin(player);
            return real == null || SkinPixels.get(real) == null ? skin : texture(new Key(skin, real, slim, ENDING, (int) (ending * ENDING_FRAMES)));
        }
        return variant < 0 ? skin : texture(new Key(skin, null, slim, Rules.stage(distortion), variant));
    }

    /** Una skin en una fase fija, sin parpadeos. */
    static ResourceLocation warped(ResourceLocation skin, boolean slim, int stage) {
        return texture(new Key(skin, null, slim, stage, 0));
    }

    /** La piel vacía de un disfraz terminado. */
    static ResourceLocation shed(ResourceLocation skin, boolean slim) {
        return texture(new Key(skin, null, slim, SHED, 0));
    }

    /** @return la textura pedida, o la skin sin tocar si todavía no se puede generar */
    private static ResourceLocation texture(Key key) {
        ResourceLocation ready = TEXTURES.get(key);
        if (ready == null) {
            ready = create(key);
            if (ready == null) {
                return key.skin;
            }
            TEXTURES.put(key, ready);
        }
        return ready;
    }

    /** Hasta que se descargan la skin y el modelo nuevos se sigue viendo lo de antes. @return si ya ha empezado el cambio */
    private static boolean start(UUID player, ResourceLocation skin, Melt melt) {
        CpmClient.Status after = CpmClient.status(player, ClientDisguises.owner(player));
        if (after == CpmClient.Status.LOADING) {
            return false;
        }
        boolean puddle = after == CpmClient.Status.READY || CpmClient.status(player, melt.before) == CpmClient.Status.READY;
        if (!puddle && (SkinPixels.get(skin) == null || SkinPixels.get(melt.from) == null)) {
            return false;
        }
        melt.start(puddle);
        return true;
    }

    /** @return una semilla distinta para cada fallo de la imagen, o 0 si ahora se ve bien */
    public static long glitch(UUID player, float distortion) {
        return Rules.stage(distortion) == 1 && variant(player, distortion) >= 0 ? slot(player) | 1L << 62 : 0;
    }

    private static long slot(UUID player) {
        return Util.getMillis() / 90 + player.hashCode();
    }

    /** Versión de la textura deformada que toca ahora, o -1 si el disfraz se ve perfecto. */
    private static int variant(UUID player, float distortion) {
        int stage = Rules.stage(distortion);
        if (stage != 1) {
            return stage == 0 ? -1 : 0;
        }
        // Cuanto más cerca está el original, más a menudo falla la imagen.
        int noise = Math.floorMod((int) (slot(player) * 0x9E3779B1L >>> 16), 100);
        return noise >= 25 + distortion * 60 ? -1 : noise % SkinWarp.GLITCHES;
    }

    private static ResourceLocation create(Key key) {
        int[] pixels = SkinPixels.get(key.skin);
        if (pixels == null || !loadAssets()) {
            return null;
        }
        int[] warped = switch (key.stage) {
            case MELT -> SkinWarp.melt(SkinPixels.get(key.from), pixels, (float) key.variant / MELT_FRAMES, key.slim);
            case ENDING -> SkinWarp.fray(pixels, SkinPixels.get(key.from), (float) key.variant / ENDING_FRAMES, key.slim);
            case SHED -> SkinWarp.shed(pixels, key.slim);
            default -> SkinWarp.warp(pixels, key.stage, key.variant, key.slim, assets);
        };
        NativeImage image = new NativeImage(64, 64, false);
        for (int i = 0; i < warped.length; i++) {
            image.setPixelRGBA(i % 64, i / 64, SkinPixels.swap(warped[i]));
        }
        ResourceLocation id = Compat.id("distorted/" + counter++);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
        return id;
    }

    private static boolean loadAssets() {
        if (assets == null) {
            int[] sculk = block("sculk"), crack = block("destroy_stage_7");
            if (sculk == null || crack == null) {
                return false;
            }
            assets = new SkinWarp.Assets(sculk, crack);
        }
        return true;
    }

    private static int[] block(String name) {
        return SkinPixels.read(vanilla("textures/block/" + name + ".png"), 16, 16, 0, 0, 16);
    }

    private static ResourceLocation vanilla(String path) {
        return ResourceLocation.tryParse(path);
    }

    static void clear() {
        TEXTURES.values().forEach(Minecraft.getInstance().getTextureManager()::release);
        TEXTURES.clear();
    }

    static void reload() {
        clear();
        assets = null;
    }
}
