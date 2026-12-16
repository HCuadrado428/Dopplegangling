package io.github.hcuadrado428.dopplegangling.client;

import io.github.hcuadrado428.dopplegangling.Disguises;
import io.github.hcuadrado428.dopplegangling.Dopplegangling;
import io.github.hcuadrado428.dopplegangling.MaskFrameEntity;
import io.github.hcuadrado428.dopplegangling.ShedSkin;
import io.github.hcuadrado428.dopplegangling.client.cpm.CpmClient;
import io.github.hcuadrado428.dopplegangling.compat.ClientCompat;
import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

public final class DoppleganglingClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Disguises.clientLookup = ClientDisguises::owner;
        ClientCompat.receive(ClientDisguises::accept);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientDisguises.tick();
            Dripping.tick(client);
            CpmClient.tick(client);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            ClientDisguises.clear();
            MonsterTextures.clear();
            CpmClient.clear();
        }));
        ColorProviderRegistry.ITEM.register(HairTints::hair, Dopplegangling.HAIR);
        ColorProviderRegistry.ITEM.register(HairTints::potion, Dopplegangling.POTION);
        ColorProviderRegistry.ITEM.register(MaskTints::color, Dopplegangling.MASK);
        HidingMaskRenderer.register();
        BlockEntityRendererRegistry.register(MaskFrameEntity.TYPE, MaskFrameRenderer::new);
        EntityRendererRegistry.register(ShedSkin.TYPE, ShedSkinRenderer::new);
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerRenderer players) {
                helper.register(new MonsterLayer(players));
            }
        });
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return Compat.id("skins");
            }

            @Override
            public void onResourceManagerReload(ResourceManager manager) {
                MonsterTextures.reload();
                SkinPixels.clear();
                HairTints.clear();
                MaskTints.clear();
            }
        });
    }
}
