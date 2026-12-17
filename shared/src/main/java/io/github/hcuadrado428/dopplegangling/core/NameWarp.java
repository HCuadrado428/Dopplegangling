package io.github.hcuadrado428.dopplegangling.core;

import java.util.Random;

/** Un nombre que se rompe cuando el original se acerca: las letras se descolocan y luego dejan de poder leerse. */
public final class NameWarp {
    /** @param hidden qué letras ya no se pueden leer */
    public record Broken(String letters, boolean[] hidden) {
    }

    private NameWarp() {
    }

    /** @param distortion como en {@link Rules#distortion} */
    public static Broken warp(String name, float distortion, long seed) {
        char[] letters = name.toCharArray();
        boolean[] hidden = new boolean[letters.length];
        Random random = new Random(seed * 0x9E3779B97F4A7C15L);
        int stage = Rules.stage(distortion);
        if (letters.length == 0 || stage == 0) {
            return new Broken(name, hidden);
        }
        if (stage == 3) {
            java.util.Arrays.fill(hidden, true);
            return new Broken(name, hidden);
        }
        if (stage == 1) {
            // Un fallo breve: dos letras vecinas cambiadas o una ilegible.
            if (letters.length > 1 && random.nextBoolean()) {
                int i = random.nextInt(letters.length - 1);
                swap(letters, i, i + 1);
            } else {
                hidden[random.nextInt(letters.length)] = true;
            }
            return new Broken(new String(letters), hidden);
        }
        float depth = Math.min(1, (distortion - 1) / 1.3f);
        for (int i = 0; i < 1 + depth * letters.length; i++) {
            swap(letters, random.nextInt(letters.length), random.nextInt(letters.length));
        }
        for (int i = 0; i < hidden.length; i++) {
            hidden[i] = random.nextFloat() < 0.1f + 0.6f * depth;
        }
        return new Broken(new String(letters), hidden);
    }

    private static void swap(char[] letters, int a, int b) {
        char c = letters[a];
        letters[a] = letters[b];
        letters[b] = c;
    }
}
