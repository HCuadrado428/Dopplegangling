package io.github.hcuadrado428.dopplegangling;

/** Lo implementa cada jugador mediante un mixin. Solo lo usa el servidor. */
public interface DisguiseHolder {
    State dopplegangling$state();

    final class State {
        /** La identidad que ven ahora los demás, o {@code null}. */
        Owner owner;
        /** La de la última poción bebida. Puede estar tapada por una máscara. */
        Owner potion;
        float distortion;
        /** Si dura todavía un encuentro que ya ha gastado la máscara. */
        boolean encounter;
        /** Tick en el que acaba la exposición tras romperse la máscara, o 0. */
        int exposedUntil;

        public Owner owner() {
            return owner;
        }

        public float distortion() {
            return distortion;
        }

        void copy(State other) {
            owner = other.owner;
            potion = other.potion;
            distortion = other.distortion;
            encounter = other.encounter;
            exposedUntil = other.exposedUntil;
        }
    }
}
