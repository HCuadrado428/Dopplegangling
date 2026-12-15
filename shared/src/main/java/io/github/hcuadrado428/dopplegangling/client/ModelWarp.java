package io.github.hcuadrado428.dopplegangling.client;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Deforma el cuerpo del jugador: brazos largos y cabeza levantada para dejar sitio a la boca. */
public final class ModelWarp {
    private static final float ARM_TOP = 2;
    static final float HEAD_LIFT = 4;

    private ModelWarp() {
    }

    /** Cuánto se ha abierto la boca, de 0 a 1. */
    static float mouth(float distortion) {
        return Mth.clamp(distortion - 2, 0, 1);
    }

    public static void apply(PlayerModel<?> model, float distortion) {
        float bend = Mth.clamp(distortion - 1, 0, 1), mouth = mouth(distortion);
        float arms = 1 + 0.4f * bend + 0.35f * mouth;
        float head = 1 + 0.1f * bend * (1 - mouth);
        stretch(model.rightArm, arms);
        stretch(model.leftArm, arms);
        model.head.xScale = model.head.yScale = model.head.zScale = head;
        model.head.y -= HEAD_LIFT * mouth;
        copy(model);
    }

    /** Las piezas que deforma {@link #apply}. Otros mods pueden sustituirlas, así que se guardan para devolverlas a su tamaño. */
    public static ModelPart[] parts(PlayerModel<?> model) {
        return new ModelPart[]{model.head, model.hat, model.rightArm, model.leftArm, model.rightSleeve, model.leftSleeve};
    }

    /** El modelo se comparte entre jugadores: hay que dejarlo como estaba. */
    public static void reset(ModelPart[] parts) {
        for (ModelPart part : parts) {
            part.xScale = part.yScale = part.zScale = 1;
        }
    }

    private static void stretch(ModelPart arm, float scale) {
        arm.yScale = scale;
        arm.y += ARM_TOP * (scale - 1);
    }

    private static void copy(PlayerModel<?> model) {
        model.hat.copyFrom(model.head);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
    }
}
