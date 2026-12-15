package io.github.hcuadrado428.dopplegangling.compat;

import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.SyncMessage;
import io.github.hcuadrado428.dopplegangling.client.ClientOwners;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class ClientCompat {
    private static final Map<Owner, Supplier<PlayerSkin>> SKINS = new HashMap<>();

    private ClientCompat() {
    }

    public static void receive(Consumer<SyncMessage> handler) {
        ClientPlayNetworking.registerGlobalReceiver(SyncPayload.TYPE, (payload, context) -> handler.accept(payload.message()));
    }

    public static PlayerSkin skin(Owner owner) {
        return SKINS.computeIfAbsent(ClientOwners.withSkin(owner), o -> Minecraft.getInstance().getSkinManager().lookupInsecure(Compat.profile(o))).get();
    }

    public static ResourceLocation skinTexture(Owner owner) {
        return skin(owner).texture();
    }
}
