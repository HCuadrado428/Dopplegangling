package io.github.hcuadrado428.dopplegangling.core;

import java.util.Random;

/**
 * Pudre una textura de cualquier forma y tamaño. No sabe qué parte del cuerpo es cada píxel, así que sirve para
 * los modelos que hace la gente.
 */
public final class Rot {
    private static final int CELLS = 18;
    private static final int FLESH = 0x70161A, RIM = 0x3C080C, DEEP = 0x14080A, SHADOW = 0x080406;

    private Rot() {
    }

    /** @param amount de 0 (intacta) a 1 */
    public static int[] apply(int[] argb, int width, int height, float amount) {
        int[] out = argb.clone();
        Random random = new Random(5);
        float[][] noise = new float[CELLS + 2][CELLS + 2];
        for (float[] row : noise) {
            for (int i = 0; i < row.length; i++) {
                row[i] = random.nextFloat();
            }
        }
        float lift = 0.36f * amount;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int i = y * width + x, c = argb[i];
                float grain = random.nextFloat(), tone = 0.55f + 0.6f * random.nextFloat();
                if (c >>> 24 == 0) {
                    continue;
                }
                float f = smooth(noise, (float) x / width * CELLS, (float) y / height * CELLS) + grain * 0.14f + lift;
                int sum = (c >> 16 & 255) + (c >> 8 & 255) + (c & 255);
                int color = sum < 120 ? amount > 0.4f ? SHADOW : c : f > 1.2f ? DEEP : f > 1.02f ? scale(FLESH, tone) : fade(c, sum / 3, amount);
                out[i] = c & 0xFF000000 | (sum >= 120 && f > 0.95f && f <= 1.02f ? mix(color, RIM) : color) & 0xFFFFFF;
            }
        }
        return out;
    }

    private static float smooth(float[][] noise, float x, float y) {
        int i = (int) x, j = (int) y;
        float u = x - i, v = y - j;
        return (noise[j][i] * (1 - u) + noise[j][i + 1] * u) * (1 - v) + (noise[j + 1][i] * (1 - u) + noise[j + 1][i + 1] * u) * v;
    }

    /** Más oscura y con menos color. */
    private static int fade(int c, int gray, float amount) {
        float keep = 1 - 0.45f * amount, add = gray * 0.25f * amount;
        return clamp((c >> 16 & 255) * keep + add) << 16 | clamp((c >> 8 & 255) * keep + add) << 8 | clamp((c & 255) * keep + add);
    }

    private static int scale(int c, float k) {
        return clamp((c >> 16 & 255) * k) << 16 | clamp((c >> 8 & 255) * k) << 8 | clamp((c & 255) * k);
    }

    private static int mix(int a, int b) {
        return ((a >> 1 & 0x7F7F7F) + (b >> 1 & 0x7F7F7F));
    }

    private static int clamp(float v) {
        return Math.max(0, Math.min(255, (int) v));
    }
}
