package io.github.hcuadrado428.dopplegangling.compat;

import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.SyncMessage;
import io.github.hcuadrado428.dopplegangling.client.ClientOwners;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class ClientCompat {
    private static final Map<Owner, Skin> SKINS = new HashMap<>();

    /** Empieza con la skin por defecto del dueño y se completa cuando termina la descarga. */
    public static final class Skin {
        public ResourceLocation texture;
        public String model;
        public ResourceLocation cape;
        public ResourceLocation elytra;

        private Skin(Owner owner) {
            texture = DefaultPlayerSkin.getDefaultSkin(owner.id());
            model = DefaultPlayerSkin.getSkinModelName(owner.id());
        }

        private void accept(MinecraftProfileTexture.Type type, ResourceLocation location, MinecraftProfileTexture info) {
            switch (type) {
                case SKIN -> {
                    texture = location;
                    String name = info.getMetadata("model");
                    model = name == null ? "default" : name;
                }
                case CAPE -> cape = location;
                case ELYTRA -> elytra = location;
            }
        }
    }

    private ClientCompat() {
    }

    public static void receive(Consumer<SyncMessage> handler) {
        ClientPlayNetworking.registerGlobalReceiver(Compat.CHANNEL, (client, listener, buf, sender) -> {
            SyncMessage message = SyncMessage.read(buf);
            client.execute(() -> handler.accept(message));
        });
    }

    public static Skin skin(Owner named) {
        Owner owner = ClientOwners.withSkin(named);
        Skin known = SKINS.get(owner);
        if (known != null) {
            return known;
        }
        Skin skin = new Skin(owner);
        SKINS.put(owner, skin);
        if (!owner.texture().isEmpty()) {
            Minecraft.getInstance().getSkinManager().registerSkins(Compat.profile(owner), skin::accept, false);
        }
        return skin;
    }

    public static ResourceLocation skinTexture(Owner owner) {
        return skin(owner).texture;
    }

    public static ResourceLocation skinTexture(PlayerInfo info) {
        return info.getSkinLocation();
    }

    public static boolean isSlim(Owner owner) {
        return "slim".equals(skin(owner).model);
    }

    public static void render(PlayerModel<?> model, PoseStack pose, VertexConsumer vertices, int light) {
        model.renderToBuffer(pose, vertices, light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
    }
}
