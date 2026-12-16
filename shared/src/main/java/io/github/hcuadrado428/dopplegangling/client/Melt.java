package io.github.hcuadrado428.dopplegangling.client;

import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;

/** Un cambio de aspecto: la skin anterior se derrite durante dos segundos. */
final class Melt {
    private static final float MILLIS = 2000;
    /** Si la skin nueva no llega en este tiempo, se cambia de golpe. */
    private static final long MAX_WAIT = 4000;

    final ResourceLocation from;
    private final long created = Util.getMillis();
    private long start;

    Melt(ResourceLocation from) {
        this.from = from;
    }

    /** De 0 a 1. Empieza a contar la primera vez que se pide, cuando ya hay algo que dibujar. */
    float progress() {
        if (start == 0) {
            start = Util.getMillis();
        }
        return Math.min(1, (Util.getMillis() - start) / MILLIS);
    }

    boolean isOver() {
        long now = Util.getMillis();
        return start == 0 ? now - created > MAX_WAIT : now - start >= MILLIS;
    }

    /** El cuerpo se estira y vuelve a su sitio. */
    float bend() {
        return start == 0 ? 0 : 1 + 0.8f * (float) Math.sin(Math.PI * progress());
    }
}
