package io.github.hcuadrado428.dopplegangling.client;

import io.github.hcuadrado428.dopplegangling.Owner;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;

/**
 * Un cambio de aspecto, que dura dos segundos. Con dos skins normales, la anterior se derrite y descubre la otra.
 * Si alguna tiene un modelo propio, el cuerpo entero se derrite hasta quedar en un charco y de ahí sale el nuevo.
 */
final class Melt {
    private static final float MILLIS = 2000;
    /** Si el aspecto nuevo no llega en este tiempo, se cambia de golpe. */
    private static final long MAX_WAIT = 4000;

    /** El aspecto anterior. El dueño es {@code null} si no iba disfrazado. */
    final ResourceLocation from;
    final Owner before;
    private final long created = Util.getMillis();
    private long start;
    private boolean puddle;

    Melt(ResourceLocation from, Owner before) {
        this.from = from;
        this.before = before;
    }

    boolean isStarted() {
        return start != 0;
    }

    /** Empieza cuando ya hay algo que dibujar. */
    void start(boolean asPuddle) {
        if (start == 0) {
            start = Util.getMillis();
            puddle = asPuddle;
        }
    }

    /** De 0 a 1. */
    float progress() {
        return start == 0 ? 0 : Math.min(1, (Util.getMillis() - start) / MILLIS);
    }

    boolean isOver() {
        long now = Util.getMillis();
        return start == 0 ? now - created > MAX_WAIT : now - start >= MILLIS;
    }

    boolean isPuddle() {
        return puddle;
    }

    /** Si todavía hay que enseñar el modelo anterior. */
    boolean showsOld() {
        return start == 0 || puddle && progress() < 0.5f;
    }

    /** Cuánto se ha hundido el cuerpo en el charco, de 0 a 1. */
    float depth() {
        return puddle ? 1 - Math.abs(2 * progress() - 1) : 0;
    }

    /** El cuerpo se estira y vuelve a su sitio. */
    float bend() {
        return start == 0 || puddle ? 0 : 1 + 0.8f * (float) Math.sin(Math.PI * progress());
    }
}
