package io.github.hcuadrado428.dopplegangling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.hcuadrado428.dopplegangling.HidingMaskItem;
import io.github.hcuadrado428.dopplegangling.MaskFrameBlock;
import io.github.hcuadrado428.dopplegangling.MaskFrameEntity;
import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.client.cpm.CpmClient;
import io.github.hcuadrado428.dopplegangling.compat.ClientCompat;
import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** La máscara colgada y, si el marco tiene chapa, su nombre. El marco es un modelo de bloque normal. */
final class MaskFrameRenderer implements BlockEntityRenderer<MaskFrameEntity> {
    /** Del centro del bloque al de una careta pegada a la pared, en píxeles. */
    private static final float DEPTH = 6.8f;
    private static final float LEAN = 6.5f;
    private static final float CENTER_Y = 4, CENTER_Z = 4.2f;
    private static final float PLATE_WIDTH = 7.2f / 16, PLATE_Y = 5.8f / 16, PLATE_Z = 6.45f / 16, TEXT_SCALE = 0.011f;
    /** Cuánto sale una cabeza entera respecto a una careta, en píxeles. */
    private static final float HEAD_OUT = -5;
    private static final double READ_DISTANCE = 8;
    private static final int INK = 0xFF3A2A10;

    private final Font font;
    private final ModelPart face = face();
    private final Map<Owner, ItemStack> heads = new HashMap<>();

    MaskFrameRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    /** La cara y el pelo de una skin, con el mismo tamaño que las caretas. Los bordes usan los píxeles de al lado. */
    static ModelPart face() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("face", CubeListBuilder.create()
                .texOffs(7, 7).addBox(-4, -8, -5.5f, 8, 8, 1, new CubeDeformation(0.4f))
                .texOffs(39, 7).addBox(-4, -8, -5.5f, 8, 8, 1, new CubeDeformation(0.65f)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("face");
    }

    /** Deja el origen en el centro del bloque, como en los modelos de entidad: la Y crece hacia abajo y la cara mira hacia -Z. */
    static void face(PoseStack pose, Direction facing) {
        pose.translate(0.5f, 0.5f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(180));
    }

    /** Coloca la careta delante del marco y la gira sobre su centro. */
    static void aim(PoseStack pose, float push, float yaw, float pitch) {
        // Al girar sale un poco más, para que las orejas y los gorros no se metan en el marco.
        pose.translate(0, 0, (DEPTH - push - LEAN * Math.abs(Mth.sin(yaw * Mth.DEG_TO_RAD))) / 16);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        pose.translate(0, CENTER_Y / 16, CENTER_Z / 16);
    }

    @Override
    public void render(MaskFrameEntity frame, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemStack mask = frame.getMask();
        if (mask.isEmpty() || !(frame.getBlockState().getBlock() instanceof MaskFrameBlock block)) {
            return;
        }
        pose.pushPose();
        face(pose, frame.getBlockState().getValue(MaskFrameBlock.FACING));
        if (block.plate && Vec3.atCenterOf(frame.getBlockPos()).closerThan(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), READ_DISTANCE)) {
            plate(name(mask), pose, buffers, light);
        }
        aim(pose, block.push, frame.yaw(partialTick), frame.pitch(partialTick));
        if (mask.getItem() instanceof HidingMaskItem) {
            HidingMaskRenderer.renderHung(mask, pose, buffers, light);
        } else {
            Owner owner = Compat.getOwner(mask);
            if (owner != null && CpmClient.hasModel(owner)) {
                head(owner, pose, buffers, light, frame);
            } else if (owner != null) {
                face.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(ClientCompat.skinTexture(owner))), light, OverlayTexture.NO_OVERLAY);
            }
        }
        pose.popPose();
    }

    /** Si la persona tiene un modelo, cuelga su cabeza entera: el juego y CPM ya saben dibujarla como objeto. */
    private void head(Owner owner, PoseStack pose, MultiBufferSource buffers, int light, MaskFrameEntity frame) {
        pose.translate(0, 0, HEAD_OUT / 16);
        pose.mulPose(Axis.XP.rotationDegrees(180));
        pose.translate(0, 0.5f, 0);
        Minecraft.getInstance().getItemRenderer().renderStatic(heads.computeIfAbsent(owner, Compat::headOf), ItemDisplayContext.NONE, light,
                OverlayTexture.NO_OVERLAY, pose, buffers, frame.getLevel(), 0);
    }

    /** El nombre que le hayan puesto en el yunque, el de la persona copiada o el de la careta. */
    static Component name(ItemStack mask) {
        Owner owner = mask.getItem() instanceof HidingMaskItem ? null : Compat.getOwner(mask);
        if (Compat.hasCustomName(mask)) {
            return mask.getHoverName();
        }
        return owner != null ? Component.literal(owner.name()) : Component.translatable(mask.getDescriptionId() + ".short");
    }

    private void plate(Component name, PoseStack pose, MultiBufferSource buffers, int light) {
        int width = Math.max(1, font.width(name));
        float scale = Math.min(TEXT_SCALE, PLATE_WIDTH / width);
        pose.pushPose();
        pose.translate(0, PLATE_Y, PLATE_Z);
        pose.scale(scale, scale, scale);
        font.drawInBatch(name, -width / 2f, -3.5f, INK, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, light);
        pose.popPose();
    }
}
