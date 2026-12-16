package io.github.hcuadrado428.dopplegangling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.hcuadrado428.dopplegangling.client.cpm.CpmWarp;
import io.github.hcuadrado428.dopplegangling.compat.Compat;
import io.github.hcuadrado428.dopplegangling.core.Rules;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Lo que el modelo del jugador no tiene: la boca abierta, las garras y el brillo del pecho. */
final class MonsterLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE = Compat.id("textures/entity/mouth.png");
    private static final ResourceLocation GLOW = Compat.id("textures/entity/glow.png");
    private static final float CLAW_LENGTH = 2.2f;
    private final ModelPart mouth = box(0, 0, 64, 32, -3.5f, 5, 7);
    /** Tapa la parte de arriba de la mandíbula, que si no enseñaría un trozo de la cara. */
    private final ModelPart gum = box(0, 16, 64, 32, -4, 1, 8);
    /** La región (0, 6) hace que los lados de la mandíbula usen las dos últimas filas de la cabeza. */
    private final ModelPart jaw = box(0, 6, 64, 64, -4, 2, 8);

    private final ModelPart rightClaws = claws(1);
    private final ModelPart leftClaws = claws(-1);
    private final ModelPart heart = bake(CubeListBuilder.create().texOffs(32, 0).addBox(-4, 0, -2, 8, 12, 4, new CubeDeformation(0.02f)), 64, 32);

    MonsterLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }

    private static ModelPart box(int u, int v, int sheetWidth, int sheetHeight, float corner, int height, int width) {
        return bake(CubeListBuilder.create().texOffs(u, v).addBox(corner, 0, corner, width, height, width), sheetWidth, sheetHeight);
    }

    /** Tres garras bajo la mano. Caben también en los brazos finos. */
    private static ModelPart claws(float side) {
        CubeListBuilder cubes = CubeListBuilder.create().texOffs(36, 0);
        for (int i = 0; i < 3; i++) {
            cubes.addBox(side * (-1.45f + 0.95f * i) - 0.4f, 0, i == 1 ? -2 : -1.6f, 0.8f, CLAW_LENGTH, 0.8f);
        }
        return bake(cubes, 64, 32);
    }

    private static ModelPart bake(CubeListBuilder cubes, int sheetWidth, int sheetHeight) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("box", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, sheetWidth, sheetHeight).bakeRoot().getChild("box");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        float distortion = ClientDisguises.distortion(player.getUUID(), partialTick);
        float open = ModelWarp.mouth(distortion);
        if (open <= 0 || player.isInvisible() || CpmWarp.replaces(player.getUUID())) {
            return;
        }
        mouth(pose, buffers, light, player, open);
        claws(pose, buffers, light, player, open);
        if (Rules.stage(distortion) == 3) {
            glow(pose, buffers, getParentModel().body, heart);
        }
    }

    private static void glow(PoseStack pose, MultiBufferSource buffers, ModelPart parent, ModelPart part) {
        pose.pushPose();
        parent.translateAndRotate(pose);
        part.render(pose, buffers.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private void claws(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float open) {
        for (boolean right : new boolean[]{true, false}) {
            pose.pushPose();
            (right ? getParentModel().rightArm : getParentModel().leftArm).translateAndRotate(pose);
            ModelPart claws = right ? rightClaws : leftClaws;
            claws.y = 9.9f;
            claws.yScale = open;
            claws.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, LivingEntityRenderer.getOverlayCoords(player, 0));
            pose.popPose();
        }
    }

    private void mouth(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float open) {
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
