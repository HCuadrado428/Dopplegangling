package io.github.hcuadrado428.dopplegangling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.hcuadrado428.dopplegangling.Dopplegangling;
import io.github.hcuadrado428.dopplegangling.client.cpm.CpmHead;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Dibuja una careta sobre la cara de quien la lleva. */
final class HidingMaskRenderer implements ArmorRenderer {
    private static final Map<Item, HidingMaskRenderer> LOOKS = new HashMap<>();
    /** La Comet tiene 14 píxeles de lado donde las demás tienen 8. */
    private static final float COMET_SCALE = 8.8f / 14;
    /** En qué fila de la textura está la cinta. */
    private static final int STRAP = 32, JESTER_STRAP = 40;

    private final ResourceLocation texture;
    /** La que se ve cuando la pareja de un dúo ha muerto. */
    private final ResourceLocation mourning;
    private final ModelPart mask;
    private final ModelPart strap;
    /** Cada aspecto mojado, empezando por {@link Wetness#DAMP}. Vacío si a esta careta no se le corre la pintura. */
    private final List<Wet> wet;

    private record Wet(ResourceLocation texture, ModelPart drips) {
    }

    private HidingMaskRenderer(Item item, Item mourningLook, ModelPart mask, int strapV, List<Wet> wet) {
        texture = texture(item);
        mourning = texture(mourningLook);
        this.wet = wet;
        this.mask = mask;
        strap = bake(CubeListBuilder.create().texOffs(0, strapV).addBox(-4, -5, -4, 8, 1, 8, new CubeDeformation(0.55f)));
        LOOKS.put(item, this);
    }

    private static ModelPart bake(CubeListBuilder cubes) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("mask", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("mask");
    }

    private static ResourceLocation texture(Item item) {
        return Compat.id("textures/entity/" + BuiltInRegistries.ITEM.getKey(item).getPath() + ".png");
    }

    static void register() {
        register(Dopplegangling.CLOWN_MASK, Dopplegangling.CLOWN_MASK, clown(), STRAP, List.of(
                new Wet(Compat.id("textures/entity/clown_mask_damp.png"), bake(drips(1, 1))),
                new Wet(Compat.id("textures/entity/clown_mask_soaked.png"), bake(drips(1, 3, 2, 1, 5, 1, 6, 2)))));
        register(Dopplegangling.PIG_MASK, Dopplegangling.PIG_MASK, pig(), STRAP, List.of());
        register(Dopplegangling.JESTER_MASK, Dopplegangling.JESTER_MASK, jester(), JESTER_STRAP, List.of(
                new Wet(Compat.id("textures/entity/jester_mask_damp.png"), bake(drips(6, 1))),
                new Wet(Compat.id("textures/entity/jester_mask_soaked.png"), bake(drips(1, 2, 3, 1, 4, 2, 6, 3, 7, 1)))));
        register(Dopplegangling.COMEDY_MASK, Dopplegangling.TRAGEDY_MASK, theatre(), STRAP, List.of());
        register(Dopplegangling.TRAGEDY_MASK, Dopplegangling.TRAGEDY_MASK, theatre(), STRAP, List.of());
        ArmorRenderer.register(new HidingMaskRenderer(Dopplegangling.COMET_MASK, Dopplegangling.COMET_MASK, comet(), STRAP, List.of()), Dopplegangling.COMET_MASK);
    }

    private static void register(Item item, Item mourningLook, CubeListBuilder cubes, int strapV, List<Wet> wet) {
        ArmorRenderer.register(new HidingMaskRenderer(item, mourningLook, bake(cubes), strapV, wet), item);
    }

    /** La tabla de la cara. */
    private static CubeListBuilder face() {
        return CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -5.5f, 8, 8, 1, new CubeDeformation(0.4f));
    }

    /** Chorros de pintura que cuelgan de la barbilla: pares de columna y largo. */
    static CubeListBuilder drips(int... columns) {
        CubeListBuilder cubes = CubeListBuilder.create();
        for (int i = 0; i < columns.length; i += 2) {
            cubes.texOffs(i / 2 * 5, 52).addBox(-4.35f + 1.1f * columns[i], 0.35f, -5.5f, 1, columns[i + 1], 1, new CubeDeformation(-0.06f));
        }
        return cubes;
    }

    static CubeListBuilder clown() {
        return face()
                .texOffs(20, 0).addBox(-1, -4.6f, -7, 2, 2, 2)
                .texOffs(0, 12).addBox(-6, -10, -4.4f, 3, 3, 3)
                .texOffs(14, 12).addBox(3, -10, -4.4f, 3, 3, 3);
    }

    static CubeListBuilder pig() {
        return face()
                .texOffs(20, 0).addBox(-2, -3.9f, -7.4f, 4, 3, 2)
                .texOffs(0, 12).addBox(-5.6f, -9.8f, -6.1f, 3, 3, 2)
                .texOffs(14, 12).addBox(2.6f, -9.8f, -6.1f, 3, 3, 2);
    }

    static CubeListBuilder jester() {
        CubeDeformation thinner = new CubeDeformation(-0.05f);
        return face()
                .texOffs(20, 0).addBox(-1, -4.6f, -6.5f, 2, 2, 1)
                .texOffs(0, 12).addBox(-4.4f, -11, -5.2f, 4, 3, 3)
                .texOffs(0, 19).addBox(-7.4f, -9.9f, -5.2f, 3, 4, 3, thinner)
                .texOffs(0, 27).addBox(-7.3f, -6.2f, -5, 2, 2, 2)
                .texOffs(32, 12).addBox(0.4f, -11, -5.2f, 4, 3, 3)
                .texOffs(32, 19).addBox(4.4f, -9.9f, -5.2f, 3, 4, 3, thinner)
                .texOffs(32, 27).addBox(5.3f, -6.2f, -5, 2, 2, 2);
    }

    static CubeListBuilder theatre() {
        return face().texOffs(20, 0).addBox(-1, -5, -6.7f, 2, 2, 1);
    }

    /** Una tabla lisa con las esquinas recortadas en escalones. Cada escalón es una pieza, para que tenga grosor. */
    static ModelPart comet() {
        CubeListBuilder cubes = CubeListBuilder.create();
        int[][] rows = {{0, 1, 10}, {1, 1, 12}, {2, 10, 14}, {12, 1, 12}, {13, 1, 10}};
        int v = 0;
        for (int[] row : rows) {
            cubes.texOffs(0, v).addBox(-row[2] / 2f, -13.36f + row[0], -9.32f, row[2], row[1], 2);
            v += row[1] + 3;
        }
        ModelPart part = bake(cubes);
        part.xScale = part.yScale = part.zScale = COMET_SCALE;
        return part;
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
        if (!(entity instanceof Player player) || !CpmHead.place(player, pose)) {
            model.head.translateAndRotate(pose);
        }
        int stage = wet.isEmpty() ? Wetness.DRY : Wetness.stage(entity);
        VertexConsumer vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(stage == Wetness.DRY ? look(stack) : wet.get(stage - 1).texture));
        mask.render(pose, vertices, light, OverlayTexture.NO_OVERLAY);
        strap.render(pose, vertices, light, OverlayTexture.NO_OVERLAY);
        if (stage != Wetness.DRY) {
            wet.get(stage - 1).drips.render(pose, vertices, light, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
    }

    private ResourceLocation look(ItemStack stack) {
        return Compat.isMourning(stack) ? mourning : texture;
    }

    /** La careta en un marco: sin la cinta y siempre seca. */
    static void renderHung(ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light) {
        HidingMaskRenderer renderer = LOOKS.get(stack.getItem());
        if (renderer != null) {
            renderer.mask.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(renderer.look(stack))), light, OverlayTexture.NO_OVERLAY);
        }
    }
}
