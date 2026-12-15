package io.github.hcuadrado428.dopplegangling.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Pinta el mechón de pelo a partir de los píxeles reales de una skin de 64x64 (ARGB).
 * Cada píxel del mechón tiene su propio índice de tinte en models/item/player_hair.json, en este mismo orden.
 */
public final class HairColors {
    /** Un píxel por palabra: x, y, sombra (0-4), fila del pelo (0-15, de coronilla a nuca), columna (0-7). x, y y fila en hexadecimal. */
    private static final String LAYOUT =
            "1b200 1c301 1d102 1e003 1f004 2b401 2c202 2d303 2e104 3c403 " +
            "3d204 3e105 48110 49101 4d005 4e006 4f007 54280 55160 56150 " +
            "57130 58321 59412 5a104 622b0 63190 64180 65170 66351 67342 " +
            "68432 69123 6a415 6b106 721b0 731a0 74391 75371 76462 77453 " +
            "78143 79434 7a226 7b117 810d0 822c1 833b1 843a1 85482 86473 " +
            "87163 88154 89445 8a036 910e1 920d1 933c1 944a2 95492 96183 " +
            "97174 98465 99255 9a256 9b147 a00f1 a32d2 a44b2 a54a3 a6193 " +
            "a7184 a8475 a9276 aa466 ab467 ac057 b22f2 b31e2 b43c3 b51b3 " +
            "b61a4 b74a4 b8495 b9286 ba487 bb177 bc077 bd177 c21f2 c42e3 " +
            "c50d4 c60c4 c74b5 c84a5 c9096 ca097 d40f3 d50e4 d71c5 d81b5 " +
            "da0a6 db1a7 dc1a7 e50f4 e60e4 e81d5 e90c6 f60f5 f90e6 fa0d6";
    private static final int[] BAND = {0xFFD8504A, 0xFFE8665C, 0xFFB3312C, 0xFFD8504A, 0xFFB3312C, 0xFF6B1414, 0xFFB3312C, 0xFFB3312C};
    private static final float[] SHADES = {0.36f, 0.56f, 0.78f, 1.0f, 1.16f};
    private static final int NAPE = 11;
    private static final int[][] PIXELS = parse();

    private HairColors() {
    }

    private static int[][] parse() {
        String[] words = LAYOUT.split(" ");
        int[][] out = new int[words.length][];
        for (int i = 0; i < words.length; i++) {
            out[i] = new int[]{Character.digit(words[i].charAt(2), 16), Character.digit(words[i].charAt(3), 16), Character.digit(words[i].charAt(4), 16)};
        }
        return out;
    }

    public static int size() {
        return PIXELS.length + BAND.length;
    }

    /** Colores del mechón, uno por índice de tinte. */
    public static int[] lock(int[] skin) {
        int[][] hair = hair(skin);
        int[] out = new int[size()];
        for (int i = 0; i < PIXELS.length; i++) {
            int[] p = PIXELS[i];
            out[i] = shade(lift(hair[p[1]][p[2]]), 1.15f * SHADES[p[0]]);
        }
        System.arraycopy(BAND, 0, out, PIXELS.length, BAND.length);
        return out;
    }

    /** Mechón gris, para cuando todavía no se conoce la skin. */
    public static int[] unknown() {
        int[] skin = new int[4096];
        java.util.Arrays.fill(skin, 0xFFA0A0A0);
        return lock(skin);
    }

    /** Ocho colores que el líquido de la poción recorre poco a poco. */
    public static int[] liquid(int[] skin) {
        int[][] hair = hair(skin);
        int[] out = new int[8];
        for (int x = 0; x < 8; x++) {
            int r = 0, g = 0, b = 0;
            for (int y = 0; y < 16; y++) {
                int c = lift(hair[y][x]);
                r += c >> 16 & 255;
                g += c >> 8 & 255;
                b += c & 255;
            }
            out[x] = shade(rgb(r / 16, g / 16, b / 16), 1.15f);
        }
        return out;
    }

    /** Mezcla dos colores vecinos de {@link #liquid}. {@code t} va de 0 a 1 y vuelve a empezar. */
    public static int cycle(int[] colors, float t) {
        float f = (t - (float) Math.floor(t)) * colors.length;
        int i = Math.min(colors.length - 1, (int) f);
        int a = colors[i], b = colors[(i + 1) % colors.length];
        float u = f - i;
        return rgb(Math.round((a >> 16 & 255) * (1 - u) + (b >> 16 & 255) * u),
                Math.round((a >> 8 & 255) * (1 - u) + (b >> 8 & 255) * u),
                Math.round((a & 255) * (1 - u) + (b & 255) * u));
    }

    /** 16 filas (8 de coronilla y 8 de nuca) por 8 columnas, sin la piel que asoma en la nuca. */
    static int[][] hair(int[] skin) {
        int[][] g = new int[16][8];
        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 8; y++) {
                g[y][x] = visible(skin, 8 + x, 7 - y);
                g[8 + y][x] = visible(skin, 24 + x, 8 + y);
            }
        }
        int face = face(skin);
        List<int[]> good = new ArrayList<>();
        boolean[][] ok = new boolean[16][8];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 8; x++) {
                ok[y][x] = y < NAPE || !isSkin(g[y][x], face) || usedAbove(g, g[y][x]);
                if (ok[y][x]) {
                    good.add(new int[]{y, x, g[y][x]});
                }
            }
        }
        for (int y = NAPE; y < 16; y++) {
            for (int x = 0; x < 8; x++) {
                if (ok[y][x]) {
                    continue;
                }
                float best = Float.MAX_VALUE;
                for (int[] p : good) {
                    float d = Math.abs(p[0] - y) + 1.5f * Math.abs(p[1] - x);
                    if (d < best) {
                        best = d;
                        g[y][x] = p[2];
                    }
                }
            }
        }
        return g;
    }

    private static int visible(int[] skin, int x, int y) {
        int hat = skin[y * 64 + x + 32];
        return (hat >>> 24 > 127 ? hat : skin[y * 64 + x]) | 0xFF000000;
    }

    /** Color de la cara: el mediano de seis puntos de las mejillas y la barbilla. */
    private static int face(int[] skin) {
        int[][] at = {{11, 13}, {12, 13}, {10, 14}, {13, 14}, {9, 13}, {14, 13}};
        Integer[] c = new Integer[at.length];
        for (int i = 0; i < at.length; i++) {
            c[i] = skin[at[i][1] * 64 + at[i][0]] | 0xFF000000;
        }
        java.util.Arrays.sort(c, java.util.Comparator.comparingInt(HairColors::sum));
        return c[3];
    }

    /** Compara el tono y no el brillo, para reconocer también la piel en sombra. */
    private static boolean isSkin(int c, int face) {
        float m = max(c), n = max(face);
        if (m < 60 || n < 1) {
            return distance(c, face) < 30;
        }
        double d = 0;
        for (int s = 0; s <= 16; s += 8) {
            double v = (c >> s & 255) / m - (face >> s & 255) / n;
            d += v * v;
        }
        return Math.sqrt(d) < 0.25;
    }

    private static boolean usedAbove(int[][] g, int c) {
        int n = 0;
        for (int y = 0; y < NAPE; y++) {
            for (int x = 0; x < 8; x++) {
                if (distance(g[y][x], c) < 20 && ++n >= 4) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Aclara los pelos muy oscuros para que se distingan en el inventario. */
    private static int lift(int c) {
        int m = max(c);
        if (m >= 62) {
            return c;
        }
        int add = Math.round((62 - m) * 0.9f);
        return rgb((c >> 16 & 255) + add, (c >> 8 & 255) + add, (c & 255) + add);
    }

    private static int shade(int c, float f) {
        return rgb((int) ((c >> 16 & 255) * f), (int) ((c >> 8 & 255) * f), (int) ((c & 255) * f));
    }

    private static int rgb(int r, int g, int b) {
        return 0xFF000000 | Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
    }

    private static int max(int c) {
        return Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255));
    }

    private static int sum(int c) {
        return (c >> 16 & 255) + (c >> 8 & 255) + (c & 255);
    }

    private static double distance(int a, int b) {
        int r = (a >> 16 & 255) - (b >> 16 & 255), g = (a >> 8 & 255) - (b >> 8 & 255), l = (a & 255) - (b & 255);
        return Math.sqrt(r * r + g * g + l * l);
    }
}
