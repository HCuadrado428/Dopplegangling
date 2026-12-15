package io.github.hcuadrado428.dopplegangling.core;

/** Reglas del juego que no dependen de Minecraft. */
public final class Rules {
    private Rules() {
    }

    /**
     * @param yaw  hacia dónde mira la víctima, en grados de Minecraft
     * @param dx   posición del atacante menos la de la víctima
     * @param dz   posición del atacante menos la de la víctima
     * @param cone ancho del cono trasero, en grados
     */
    public static boolean isBehind(float yaw, double dx, double dz, double cone) {
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0e-4) {
            return false;
        }
        double a = Math.toRadians(yaw);
        double dot = (-Math.sin(a) * dx + Math.cos(a) * dz) / length;
        return dot <= -Math.cos(Math.toRadians(cone / 2)) + 1.0e-6;
    }

    /** 0 = disfraz perfecto, hasta 1 = parpadeo, hasta 2 = deformado, 3 = monstruo. */
    public static float distortion(double distance, double far, double mid, double near) {
        if (distance <= near) {
            return 3;
        }
        if (distance <= mid) {
            return (float) (2 - (distance - near) / (mid - near));
        }
        if (distance <= far) {
            return (float) Math.max(0.05, 1 - (distance - mid) / (far - mid));
        }
        return 0;
    }

    /** Fase que corresponde a un valor de distorsión: 0, 1, 2 o 3. */
    public static int stage(float distortion) {
        if (distortion <= 0.01f) {
            return 0;
        }
        return distortion <= 1 ? 1 : distortion <= 2.3f ? 2 : 3;
    }
}
