package io.github.hcuadrado428.dopplegangling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** La boca del monstruo: un hueco con dientes y una mandíbula hecha con la propia skin. */
final class MouthLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE = Compat.id("textures/entity/mouth.png");
    private final ModelPart mouth = box(0, 0, 64, 32, -3.5f, 5, 7);
    /** Tapa la parte de arriba de la mandíbula, que si no enseñaría un trozo de la cara. */
    private final ModelPart gum = box(0, 16, 64, 32, -4, 1, 8);
    /** La región (0, 6) hace que los lados de la mandíbula usen las dos últimas filas de la cabeza. */
    private final ModelPart jaw = box(0, 6, 64, 64, -4, 2, 8);

    MouthLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }

    private static ModelPart box(int u, int v, int sheetWidth, int sheetHeight, float corner, int height, int width) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("box",
                CubeListBuilder.create().texOffs(u, v).addBox(corner, 0, corner, width, height, width), PartPose.ZERO);
        return LayerDefinition.create(mesh, sheetWidth, sheetHeight).bakeRoot().getChild("box");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        float open = ModelWarp.mouth(ClientDisguises.distortion(player.getUUID(), partialTick));
        if (open <= 0 || player.isInvisible()) {
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
        float gap = ModelWarp.HEAD_LIFT * open;
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        mouth.y = -0.5f;
        mouth.yScale = gap / 5;
        mouth.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, overlay);
        jaw.y = gap - 2;
        jaw.xRot = 0.1f * open;
        jaw.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(player))), light, overlay);
        gum.y = jaw.y - 0.05f;
        gum.yScale = 0.05f;
        gum.xRot = jaw.xRot;
        gum.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, overlay);
        pose.popPose();
    }
}
