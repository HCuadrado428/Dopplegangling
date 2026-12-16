package io.github.hcuadrado428.dopplegangling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.ShedSkin;
import io.github.hcuadrado428.dopplegangling.client.cpm.CpmShed;
import io.github.hcuadrado428.dopplegangling.compat.ClientCompat;
import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Dibuja la muda con el modelo del jugador tumbado y aplastado. */
final class ShedSkinRenderer extends EntityRenderer<ShedSkin> {
    /** Grosor respecto al de un cuerpo normal. */
    private static final float THICKNESS = 0.16f;
    private final PlayerModel<AbstractClientPlayer> wide;
    private final PlayerModel<AbstractClientPlayer> slim;

    ShedSkinRenderer(EntityRendererProvider.Context context) {
        super(context);
        wide = limp(new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false));
        slim = limp(new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true));
    }

    /** Postura de algo que ha caído sin nadie dentro. */
    static PlayerModel<AbstractClientPlayer> limp(PlayerModel<AbstractClientPlayer> model) {
        model.young = false;
        model.head.zRot = 0.45f;
        model.head.x = 1;
        // Pequeñas diferencias de altura para que las piezas no parpadeen donde se cruzan.
        model.head.z = -0.9f;
        model.rightArm.z = 0.5f;
        model.leftArm.z = 0.7f;
        model.leftLeg.z = 0.4f;
        model.rightArm.zRot = 1.15f;
        model.leftArm.zRot = -0.35f;
        model.rightLeg.zRot = 0.12f;
        model.leftLeg.zRot = -0.42f;
        model.hat.copyFrom(model.head);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
        return model;
    }

    /** Tumba el modelo boca arriba, centrado en la entidad y casi plano. */
    static void lay(PoseStack pose, float yaw) {
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.translate(0, 0.05f, 0);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(-1, -1, THICKNESS);
        pose.translate(0, -0.75f, 0);
    }

    @Override
    public void render(ShedSkin skin, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Owner owner = skin.getOwner();
        if (owner == null) {
            return;
        }
        boolean thin = ClientCompat.isSlim(owner);
        ResourceLocation texture = MonsterTextures.shed(ClientCompat.skinTexture(owner), thin);
        pose.pushPose();
        lay(pose, yaw);
        PlayerModel<AbstractClientPlayer> body = thin ? slim : wide;
        if (!CpmShed.render(owner, body, texture, pose, buffers, light)) {
            ClientCompat.render(body, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light);
        }
        pose.popPose();
        super.render(skin, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ShedSkin skin) {
        Owner owner = skin.getOwner();
        return owner == null ? Compat.id("textures/item/pixel.png") : ClientCompat.skinTexture(owner);
    }
}
