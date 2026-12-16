package io.github.hcuadrado428.dopplegangling.client.cpm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.client.ClientDisguises;
import io.github.hcuadrado428.dopplegangling.client.MonsterTextures;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Deforma un modelo de Customizable Player Models en lugar de cambiarlo por un cuerpo humano.
 * Solo mueve, gira y estira sus piezas principales, así que sirve para cualquier forma.
 */
public final class CpmWarp {
    private static final float PIXEL = 1 / 16f;

    /** Cómo se deforma una pieza: primero se desplaza, después gira sobre su origen y al final se estira. */
    record Bend(float x, float y, float rotX, float rotZ, float scaleX, float scaleY) {
        static final Bend NONE = new Bend(0, 0, 0, 0, 1, 1);

        /** Lo que va antes de la posición de la pieza. */
        void move(Matrix4f matrix) {
            matrix.translate(x * PIXEL, y * PIXEL, 0);
        }

        /** Lo que va después. La pieza gira y se estira alrededor de su articulación. */
        void stretch(Matrix4f matrix, Vector3f joint) {
            matrix.translate(joint.x * PIXEL, joint.y * PIXEL, joint.z * PIXEL).rotateZ(rotZ).rotateX(rotX).scale(scaleX, scaleY, scaleX)
                    .translate(-joint.x * PIXEL, -joint.y * PIXEL, -joint.z * PIXEL);
        }
    }

    /** El jugador que se está dibujando, si hay que deformarlo. */
    private static UUID current;
    private static float horror, rot;
    /** Semilla del fallo que se ve en este instante, o 0. */
    private static long glitch;
    private static final List<ModelPart> STRETCHED = new ArrayList<>();

    private CpmWarp() {
    }

    /** Si el disfraz de un jugador tiene modelo: entonces se deforma ese modelo y no el cuerpo normal. */
    public static boolean replaces(UUID player) {
        return ClientDisguises.owner(player) != null && CpmClient.status(player, ClientDisguises.owner(player)) == CpmClient.Status.READY;
    }

    public static void begin(AbstractClientPlayer player, float partialTick) {
        current = null;
        rot = 0;
        UUID id = player.getUUID();
        if (!CpmClient.isAvailable() || ClientDisguises.owner(id) == null) {
            return;
        }
        float melted = ClientDisguises.puddle(id);
        boolean oldLook = ClientDisguises.shownOwner(id) != ClientDisguises.owner(id);
        if (!oldLook && !replaces(id)) {
            return;
        }
        current = id;
        float distortion = oldLook ? 0 : ClientDisguises.distortion(id, partialTick);
        horror = horror(distortion);
        glitch = oldLook ? 0 : MonsterTextures.glitch(id, distortion);
        rot = Math.max(Math.max(horror, 0.55f * ClientDisguises.ending(id)), 0.7f * melted);
    }

    public static void end() {
        current = null;
        rot = 0;
        for (ModelPart part : STRETCHED) {
            part.xScale = part.yScale = part.zScale = 1;
        }
        STRETCHED.clear();
    }

    /** En primera persona la mano no se mueve de su sitio: solo se pudre. */
    public static void beginHand(AbstractClientPlayer player) {
        begin(player, 1);
        current = null;
    }

    static void rotOnly(float amount) {
        rot = amount;
    }

    static float rot() {
        return rot;
    }

    static float horror(float distortion) {
        return (Mth.clamp(distortion - 1, 0, 1) + Mth.clamp(distortion - 2, 0, 1)) / 2;
    }

    /** Aplasta o estira el cuerpo entero, con lo que lleve encima. El origen está en los pies. */
    public static void scale(AbstractClientPlayer player, PoseStack pose) {
        UUID id = player.getUUID();
        float melted = ClientDisguises.puddle(id);
        if (melted > 0) {
            float wide = 1 + 1.1f * melted * melted;
            pose.scale(wide, 0.02f + 0.98f * (float) Math.pow(1 - melted, 1.5), wide);
        } else if (current != null) {
            float ending = ClientDisguises.ending(id), wide = 1 + 0.08f * ending - 0.05f * horror;
            pose.scale(wide, 1 - 0.18f * ending + 0.08f * horror, wide);
        }
    }

    /** @param part el nombre que le da CPM */
    static Bend bend(String part) {
        if (current == null) {
            return Bend.NONE;
        }
        if (glitch != 0) {
            Random random = new Random(glitch * 31 + part.hashCode());
            return random.nextInt(3) == 0 ? Bend.NONE : new Bend(random.nextFloat() * 7 - 3.5f, random.nextFloat() * 2.4f - 1.2f, 0, 0, 1, 1);
        }
        return horror == 0 ? Bend.NONE : horror(part, horror);
    }

    /** Las piezas de la armadura se deforman igual que el cuerpo que cubren. */
    static Bend horror(String part, float k) {
        if (part.contains("ARM") && part.endsWith("_ARM")) {
            float side = part.contains("RIGHT") ? 1 : -1;
            return new Bend(0, 0, -0.25f * k, 0.22f * k * side, 1 - 0.15f * k, 1 + 0.75f * k);
        }
        return switch (part) {
            case "HEAD", "ARMOR_HELMET" -> new Bend(0, 0, 0, 0.2f * k, 1 - 0.12f * k, 1 + 0.55f * k);
            case "BODY", "ARMOR_BODY", "ARMOR_LEGGINGS_BODY" -> new Bend(0, 0, 0, 0, 1 - 0.2f * k, 1);
            default -> Bend.NONE;
        };
    }

    /** CPM está colocando una pieza. @param before si todavía no la ha llevado a su posición */
    public static void transform(Object stack, Object renderer, boolean before) {
        if (current == null) {
            return;
        }
        try {
            Object part = Reflect.call(renderer, "getPart");
            Bend bend = part == null ? Bend.NONE : bend(part.toString());
            if (bend == Bend.NONE) {
                return;
            }
            if (before) {
                Reflect.call(stack, "translate", (double) bend.x * PIXEL, (double) bend.y * PIXEL, 0d);
            } else {
                Object rotation = Reflect.type("cpl.math.Rotation").getConstructor(float.class, float.class, float.class, boolean.class)
                        .newInstance(bend.rotX, 0f, bend.rotZ, false);
                Vector3f joint = CpmHead.joint(Reflect.get(Reflect.call(renderer, "getHolder"), "def"), part).at();
                Reflect.call(stack, "translate", (double) joint.x * PIXEL, (double) joint.y * PIXEL, (double) joint.z * PIXEL);
                Reflect.call(stack, "rotate", Reflect.call(rotation, "asQ"));
                Reflect.call(stack, "scale", bend.scaleX, bend.scaleY, bend.scaleX);
                Reflect.call(stack, "translate", (double) -joint.x * PIXEL, (double) -joint.y * PIXEL, (double) -joint.z * PIXEL);
            }
        } catch (ReflectiveOperationException e) {
            CpmClient.fail(e);
        }
    }

    /** CPM va a dibujar una de las piezas normales del jugador, que muchos modelos conservan. */
    public static void transformVanilla(Object from, Object to) {
        if (current == null || !(to instanceof ModelPart target) || !(from instanceof ModelPart) || from.getClass() == ModelPart.class || to.getClass() != ModelPart.class) {
            return;
        }
        try {
            Object part = Reflect.call(from, "getPart");
            Bend bend = part == null ? Bend.NONE : bend(part.toString());
            if (bend != Bend.NONE) {
                target.x += bend.x;
                target.y += bend.y;
                target.xRot += bend.rotX;
                target.zRot += bend.rotZ;
                target.xScale = target.zScale = bend.scaleX;
                target.yScale = bend.scaleY;
                STRETCHED.add(target);
            }
        } catch (ReflectiveOperationException e) {
            CpmClient.fail(e);
        }
    }

    /** Lleva lo que sostiene en la mano hasta donde acaba el brazo estirado. */
    public static void hold(HumanoidArm arm, PoseStack pose) {
        if (current == null) {
            return;
        }
        Bend bend = bend(arm == HumanoidArm.RIGHT ? "RIGHT_ARM" : "LEFT_ARM");
        Owner owner = ClientDisguises.shownOwner(current);
        Object model = bend == Bend.NONE || owner == null ? null : CpmClient.model(CpmClient.copy(current.toString(), owner));
        // Si el modelo decide dónde van los objetos, ya están bien colocados.
        if (model != null && !CpmHead.placesItems(model, arm)) {
            CpmHead.Joint shoulder = CpmHead.joint(model, arm);
            Vector3f joint = shoulder.at();
            pose.translate((bend.x + joint.x) * PIXEL, (bend.y + joint.y) * PIXEL, joint.z * PIXEL);
            pose.mulPose(Axis.ZP.rotation(bend.rotZ));
            pose.mulPose(Axis.XP.rotation(bend.rotX));
            // Se separa del hombro lo mismo que la mano, pero el objeto no se estira.
            pose.translate(-joint.x * PIXEL, (shoulder.length() * (bend.scaleY - 1) - joint.y) * PIXEL, -joint.z * PIXEL);
        }
    }
}
