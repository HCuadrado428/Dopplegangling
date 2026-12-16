package io.github.hcuadrado428.dopplegangling.client.cpm;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.compat.ClientCompat;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** La muda de alguien que tenía modelo: su modelo vacío y medio podrido. */
public final class CpmShed {
    private static final float ROT = 0.6f;

    private CpmShed() {
    }

    /** Dibuja el modelo con la postura que tenga {@code body}. @return {@code false} si no tiene modelo */
    public static boolean render(Owner owner, PlayerModel<?> body, ResourceLocation skin, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!CpmClient.isAvailable()) {
            return false;
        }
        GameProfile profile = CpmClient.copy("shed " + owner.id(), owner);
        if (CpmClient.model(profile) == null) {
            return false;
        }
        try {
            Object player = CpmClient.player(profile);
            Class<?> states = Reflect.type("cpm.shared.animation.AnimationState"), modes = Reflect.type("cpm.shared.animation.AnimationEngine$AnimationMode");
            Object state = states.getConstructor(modes).newInstance(Reflect.getStatic(modes, "PLAYER"));
            Reflect.call(Reflect.get(player, "persistentState"), "apply", state);
            Object manager = Reflect.get(Reflect.getStatic(Reflect.type("cpm.client.CustomPlayerModelsClient"), "INSTANCE"), "manager");
            Reflect.call(manager, "bindPlayerState", player, buffers, body, null, state);
            try {
                CpmWarp.rotOnly(ROT);
                Object texture = Reflect.type("cpm.client.ModelTexture").getConstructor(ResourceLocation.class).newInstance(skin);
                Object sheet = Reflect.getStatic(Reflect.type("cpm.shared.model.TextureSheetType"), "SKIN");
                Reflect.call(Reflect.call(CpmClient.access(), "getPlayerRenderManager"), "bindSkin", body, texture, sheet);
                ClientCompat.render(body, pose, buffers.getBuffer((RenderType) Reflect.call(texture, "getRenderType")), light);
            } finally {
                CpmWarp.rotOnly(0);
                Reflect.call(manager, "unbindFlush", body);
            }
            return true;
        } catch (ReflectiveOperationException e) {
            CpmClient.fail(e);
            return false;
        }
    }
}
