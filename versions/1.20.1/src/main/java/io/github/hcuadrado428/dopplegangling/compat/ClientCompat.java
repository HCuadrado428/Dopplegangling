package io.github.hcuadrado428.dopplegangling.compat;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.SyncMessage;
import io.github.hcuadrado428.dopplegangling.VisionMessage;
import io.github.hcuadrado428.dopplegangling.client.ClientOwners;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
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

    public static void receiveVisions(Consumer<VisionMessage> handler) {
        ClientPlayNetworking.registerGlobalReceiver(Compat.VISIONS, (client, listener, buf, sender) -> {
            VisionMessage message = VisionMessage.read(buf);
            client.execute(() -> handler.accept(message));
        });
    }

    public static void onTooltip(BiConsumer<ItemStack, List<Component>> handler) {
        ItemTooltipCallback.EVENT.register((stack, flag, lines) -> handler.accept(stack, lines));
    }

    /** Pregunta a Mojang el nombre y la skin de alguien. Tarda: no se puede usar en el hilo del juego. @return {@code null} si no existe */
    public static Owner lookup(UUID id) {
        GameProfile profile = Minecraft.getInstance().getMinecraftSessionService().fillProfileProperties(new GameProfile(id, null), false);
        return profile.getName() == null ? null : Compat.ownerOf(profile);
    }

    public static Skin skin(Owner named) {
        Owner owner = ClientOwners.withSkin(named);
        Skin known = SKINS.get(owner);
        if (known != null) {
            return known;
        }
        Skin skin = new Skin(owner);
        SKINS.put(owner, skin);
        // En tu propio mundo, tu perfil no lleva la skin: el juego la completa al pedirla.
        if (!owner.texture().isEmpty() || owner.id().equals(Minecraft.getInstance().getUser().getProfileId())) {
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
