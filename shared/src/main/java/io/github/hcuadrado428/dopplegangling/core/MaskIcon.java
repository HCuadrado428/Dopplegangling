package io.github.hcuadrado428.dopplegangling.core;

import java.util.Arrays;

/** Dibuja el icono de una máscara, de 16x16, con la cara de una skin de 64x64. Todos los píxeles son ARGB. */
public final class MaskIcon {
    public static final int SIZE = 16;
    /** Qué columna y qué fila de la cara le toca a cada píxel. Es simétrico y alarga un poco la cara. */
    private static final int[] COLUMNS = {0, 0, 1, 1, 2, 3, 3, 4, 4, 5, 6, 6, 7, 7};
    private static final int[] ROWS = {0, 0, 1, 1, 2, 2, 3, 4, 4, 5, 5, 6, 6, 7, 7};
    private static final int HOLE = 0xFF100A0E;

    private MaskIcon() {
    }

    /**
     * @param shape el icono de Steve, del que salen la forma y la cinta
     * @param worn  el mismo icono con el desgaste que toque. Puede ser {@code shape}
     */
    public static int[] draw(int[] skin, int[] shape, int[] worn) {
        int[] face = face(skin);
        int row = eyes(face), top = 1;
        while (ROWS[top - 1] != row) {
            top++;
        }
        int[] out = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int i = y * SIZE + x;
                if (worn[i] >>> 24 == 0) {
                    continue;
                }
                if (shape[i] >>> 24 == 0) {
                    out[i] = worn[i];
                    continue;
                }
                boolean eye = x >= 3 && x <= 5 || x >= 10 && x <= 12;
                int color;
                float light = 1;
                if (x == 0 || x == SIZE - 1) {
                    color = shape[i];
                } else if (eye && (y == top || y == top + 1)) {
                    color = HOLE;
                } else {
                    color = face[ROWS[Math.max(0, y - 1)] * 8 + COLUMNS[x - 1]];
                    light = relief(shape, x, y) * grain(i) * (eye && y == top - 1 ? 0.74f : eye && y == top + 2 ? 1.07f : 1);
                }
                out[i] = shade(color, light * Math.min(1, brightness(worn[i]) / Math.max(1, brightness(shape[i]))));
            }
        }
        return out;
    }

    /** La cara con la segunda capa encima. */
    private static int[] face(int[] skin) {
        int[] face = new int[64];
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int below = skin[(8 + y) * 64 + 8 + x], above = skin[(8 + y) * 64 + 40 + x];
                float a = (above >>> 24) / 255f;
                face[y * 8 + x] = pack(red(below) * (1 - a) + red(above) * a, green(below) * (1 - a) + green(above) * a, blue(below) * (1 - a) + blue(above) * a);
            }
        }
        return face;
    }

    /** La fila de los ojos: la que más se sale del color de la piel a los lados y menos en el centro. */
    private static int eyes(int[] face) {
        int[] r = new int[24], g = new int[24], b = new int[24];
        for (int i = 0; i < 24; i++) {
            int c = face[(3 + i / 6) * 8 + 1 + i % 6];
            r[i] = red(c);
            g[i] = green(c);
            b[i] = blue(c);
        }
        int skin = pack(median(r), median(g), median(b)), best = 4;
        float most = -1;
        for (int row = 3; row <= 5; row++) {
            int y = row * 8;
            float sides = distance(face[y + 1], skin) + distance(face[y + 2], skin) + distance(face[y + 5], skin) + distance(face[y + 6], skin);
            float score = sides * (row == 3 ? 0.8f : 1) - 0.8f * (distance(face[y + 3], skin) + distance(face[y + 4], skin));
            if (score > most) {
                most = score;
                best = row;
            }
        }
        return best;
    }

    private static float median(int[] values) {
        Arrays.sort(values);
        return (values[values.length / 2 - 1] + values[values.length / 2]) / 2f;
    }

    private static int distance(int a, int b) {
        return Math.abs(red(a) - red(b)) + Math.abs(green(a) - green(b)) + Math.abs(blue(a) - blue(b));
    }

    /** Sombra a la derecha y abajo, como en los objetos del juego. */
    private static float relief(int[] shape, int x, int y) {
        if (x == 14 || empty(shape, x + 1, y)) {
            return 0.62f;
        }
        return empty(shape, x, y + 1) ? 0.7f : x == 13 ? 0.84f : x == 1 || empty(shape, x, y - 1) ? 0.95f : 1;
    }

    private static boolean empty(int[] shape, int x, int y) {
        return x < 0 || y < 0 || x >= SIZE || y >= SIZE || shape[y * SIZE + x] >>> 24 == 0;
    }

    /** Un poco de textura, siempre igual. */
    private static float grain(int i) {
        return 0.955f + (i * 0x9E3779B1 >>> 24) / 255f * 0.09f;
    }

    private static float brightness(int c) {
        return 0.3f * red(c) + 0.59f * green(c) + 0.11f * blue(c);
    }

    private static int shade(int c, float k) {
        return pack(red(c) * k, green(c) * k, blue(c) * k);
    }

    private static int red(int c) {
        return c >> 16 & 255;
    }

    private static int green(int c) {
        return c >> 8 & 255;
    }

    private static int blue(int c) {
        return c & 255;
    }

    private static int pack(float r, float g, float b) {
        return 0xFF000000 | clamp(r) << 16 | clamp(g) << 8 | clamp(b);
    }

    private static int clamp(float v) {
        return Math.max(0, Math.min(255, (int) v));
    }
}
