package io.github.hcuadrado428.dopplegangling;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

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
        /** Ticks que le quedan a la poción si está a punto de terminar y hay que enseñarlo, o 0. */
        int ending;
        /** Tick en el que acaba la exposición tras romperse la máscara, o 0. */
        int exposedUntil;
        /** A quién ha propuesto formar un dúo, y hasta qué tick vale. */
        UUID asked;
        int askedUntil;
        /** Con quién forma un dúo ahora mismo, o {@code null}, y la vida que le quedaba. */
        UUID partner;
        float partnerHealth;
        /** Los primeros jugadores a los que ha cortado el pelo, para el logro. */
        final Set<UUID> customers = new HashSet<>();

        public Owner owner() {
            return owner;
        }

        public float distortion() {
            return distortion;
        }

        public Set<UUID> customers() {
            return customers;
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
