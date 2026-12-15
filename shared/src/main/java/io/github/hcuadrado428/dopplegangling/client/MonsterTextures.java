package io.github.hcuadrado428.dopplegangling.client;

import com.mojang.blaze3d.platform.NativeImage;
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
    private record Key(ResourceLocation skin, boolean slim, int stage, int variant) {
    }

    private static final Map<Key, ResourceLocation> TEXTURES = new HashMap<>();
    private static SkinWarp.Assets assets;
    private static int counter;

    private MonsterTextures() {
    }

    /** Textura que debe llevar ahora un jugador disfrazado. Si no está deformado, devuelve la misma skin. */
    public static ResourceLocation of(UUID player, ResourceLocation skin, boolean slim) {
        float distortion = ClientDisguises.distortion(player, 1);
        int variant = variant(player, distortion);
        if (variant < 0) {
            return skin;
        }
        int stage = Rules.stage(distortion);
        Key key = new Key(skin, slim, stage, variant);
        ResourceLocation ready = TEXTURES.get(key);
        if (ready == null) {
            ready = create(key);
            if (ready == null) {
                return skin;
            }
            TEXTURES.put(key, ready);
        }
        return ready;
    }

    /** Si el disfraz se ve roto en este instante. */
    static boolean isBroken(UUID player) {
        return variant(player, ClientDisguises.distortion(player, 1)) >= 0;
    }

    /** Versión de la textura deformada que toca ahora, o -1 si el disfraz se ve perfecto. */
    private static int variant(UUID player, float distortion) {
        int stage = Rules.stage(distortion);
        if (stage != 1) {
            return stage == 0 ? -1 : 0;
        }
        // Cuanto más cerca está el original, más a menudo falla la imagen.
        long slot = Util.getMillis() / 90 + player.hashCode();
        int noise = Math.floorMod((int) (slot * 0x9E3779B1L >>> 16), 100);
        return noise >= 25 + distortion * 60 ? -1 : noise % SkinWarp.GLITCHES;
    }

    private static ResourceLocation create(Key key) {
        int[] pixels = SkinPixels.get(key.skin);
        if (pixels == null || !loadAssets()) {
            return null;
        }
        int[] warped = SkinWarp.warp(pixels, key.stage, key.variant, key.slim, assets);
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
            int[] sculk = block("sculk"), vein = block("sculk_vein"), crack = block("destroy_stage_7");
            int[] eyes = SkinPixels.read(vanilla("textures/entity/enderman/enderman_eyes.png"), 8, 8, 8, 8, 64);
            if (sculk == null || vein == null || crack == null || eyes == null) {
                return false;
            }
            assets = new SkinWarp.Assets(sculk, vein, crack, eyes);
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
