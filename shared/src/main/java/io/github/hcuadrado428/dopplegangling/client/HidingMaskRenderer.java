package io.github.hcuadrado428.dopplegangling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.hcuadrado428.dopplegangling.Dopplegangling;
import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Dibuja una careta sobre la cara de quien la lleva. */
final class HidingMaskRenderer implements ArmorRenderer {
    private final ResourceLocation texture;
    /** La que se ve cuando la pareja de un dúo ha muerto. */
    private final ResourceLocation mourning;
    private final ModelPart mask;

    private HidingMaskRenderer(Item item, Item mourningLook, CubeListBuilder cubes) {
        texture = texture(item);
        mourning = texture(mourningLook);
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("mask", cubes, PartPose.ZERO);
        mask = LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("mask");
    }

    private static ResourceLocation texture(Item item) {
        return Compat.id("textures/item/" + BuiltInRegistries.ITEM.getKey(item).getPath() + ".png");
    }

    static void register() {
        register(Dopplegangling.CLOWN_MASK, clown());
        register(Dopplegangling.PIG_MASK, pig());
        register(Dopplegangling.JESTER_MASK, jester());
        ArmorRenderer.register(new HidingMaskRenderer(Dopplegangling.COMEDY_MASK, Dopplegangling.TRAGEDY_MASK, theatre()), Dopplegangling.COMEDY_MASK);
        register(Dopplegangling.TRAGEDY_MASK, theatre());
    }

    private static void register(Item item, CubeListBuilder cubes) {
        ArmorRenderer.register(new HidingMaskRenderer(item, item, cubes), item);
    }

    /** La tabla de la cara y la cinta que la sujeta. */
    private static CubeListBuilder face(int strap) {
        return CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -8, -5.5f, 8, 8, 1, new CubeDeformation(0.4f))
                .texOffs(0, strap).addBox(-4, -5, -4, 8, 1, 8, new CubeDeformation(0.55f));
    }

    static CubeListBuilder clown() {
        return face(32)
                .texOffs(20, 0).addBox(-1, -4.6f, -7, 2, 2, 2)
                .texOffs(0, 12).addBox(-6, -10, -4.4f, 3, 3, 3)
                .texOffs(14, 12).addBox(3, -10, -4.4f, 3, 3, 3);
    }

    static CubeListBuilder pig() {
        return face(32)
                .texOffs(20, 0).addBox(-2, -3.9f, -7.4f, 4, 3, 2)
                .texOffs(0, 12).addBox(-5.6f, -9.8f, -6.1f, 3, 3, 2)
                .texOffs(14, 12).addBox(2.6f, -9.8f, -6.1f, 3, 3, 2);
    }

    static CubeListBuilder jester() {
        CubeDeformation thinner = new CubeDeformation(-0.05f);
        return face(40)
                .texOffs(20, 0).addBox(-1, -4.6f, -6.5f, 2, 2, 1)
                .texOffs(0, 12).addBox(-4.4f, -11, -5.2f, 4, 3, 3)
                .texOffs(0, 19).addBox(-7.4f, -9.9f, -5.2f, 3, 4, 3, thinner)
                .texOffs(0, 27).addBox(-7.3f, -6.2f, -5, 2, 2, 2)
                .texOffs(32, 12).addBox(0.4f, -11, -5.2f, 4, 3, 3)
                .texOffs(32, 19).addBox(4.4f, -9.9f, -5.2f, 3, 4, 3, thinner)
                .texOffs(32, 27).addBox(5.3f, -6.2f, -5, 2, 2, 2);
    }

    static CubeListBuilder theatre() {
        return face(32).texOffs(20, 0).addBox(-1, -5, -6.7f, 2, 2, 1);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, ItemStack stack, LivingEntity entity, EquipmentSlot slot, int light,
                       HumanoidModel<LivingEntity> model) {
        if (slot != EquipmentSlot.HEAD) {
            return;
        }
        pose.pushPose();
        if (model.young) {
            // Lo mismo que hace el juego con lo que llevan en la cabeza las crías.
            pose.translate(0, 0.03125f, 0);
            pose.scale(0.7f, 0.7f, 0.7f);
            pose.translate(0, 1, 0);
        }
        model.head.translateAndRotate(pose);
        mask.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(Compat.isMourning(stack) ? mourning : texture)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
