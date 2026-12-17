package io.github.hcuadrado428.dopplegangling.compat;

import com.mojang.authlib.yggdrasil.ProfileResult;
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
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class ClientCompat {
    private static final Map<Owner, Supplier<PlayerSkin>> SKINS = new HashMap<>();

    private ClientCompat() {
    }

    public static void receive(Consumer<SyncMessage> handler) {
        ClientPlayNetworking.registerGlobalReceiver(SyncPayload.TYPE, (payload, context) -> handler.accept(payload.message()));
    }

    public static void receiveVisions(Consumer<VisionMessage> handler) {
        ClientPlayNetworking.registerGlobalReceiver(VisionPayload.TYPE, (payload, context) -> handler.accept(payload.message()));
    }

    public static void onTooltip(BiConsumer<ItemStack, List<Component>> handler) {
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> handler.accept(stack, lines));
    }

    /** Pregunta a Mojang el nombre y la skin de alguien. Tarda: no se puede usar en el hilo del juego. @return {@code null} si no existe */
    public static Owner lookup(UUID id) {
        ProfileResult result = Minecraft.getInstance().getMinecraftSessionService().fetchProfile(id, false);
        return result == null ? null : Compat.ownerOf(result.profile());
    }

    public static PlayerSkin skin(Owner owner) {
        return SKINS.computeIfAbsent(ClientOwners.withSkin(owner), o -> Minecraft.getInstance().getSkinManager().lookupInsecure(Compat.profile(o))).get();
    }

    public static ResourceLocation skinTexture(Owner owner) {
        return skin(owner).texture();
    }

    public static ResourceLocation skinTexture(PlayerInfo info) {
        return info.getSkin().texture();
    }

    public static boolean isSlim(Owner owner) {
        return skin(owner).model() == PlayerSkin.Model.SLIM;
    }

    public static void render(PlayerModel<?> model, PoseStack pose, VertexConsumer vertices, int light) {
        model.renderToBuffer(pose, vertices, light, OverlayTexture.NO_OVERLAY);
    }
}
