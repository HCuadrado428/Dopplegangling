package io.github.hcuadrado428.dopplegangling.core;

import java.util.Random;

/** Deforma una skin de 64x64 (ARGB) combinándola con texturas del propio juego. */
public final class SkinWarp {
    /** Versiones distintas de la fase 1, para que la imagen parpadee. */
    public static final int GLITCHES = 3;

    /** Texturas de 16x16 (ARGB). {@code eyes} es la cara de 8x8 de los ojos del enderman. */
    public record Assets(int[] sculk, int[] vein, int[] crack, int[] eyes) {
    }

    private enum Part {HEAD, BODY, ARM, LEG}

    private record Box(Part part, int u, int v, int hatU, int hatV, int w, int h, int d) {
    }

    private record Face(int x, int y, int w, int h, int side) {
    }

    private static final int FRONT = 0, BACK = 1, RIGHT = 2, LEFT = 3, TOP = 4, BOTTOM = 5;

    private SkinWarp() {
    }

    private static Box[] boxes(boolean slim) {
        int arm = slim ? 3 : 4;
        return new Box[]{
                new Box(Part.HEAD, 0, 0, 32, 0, 8, 8, 8),
                new Box(Part.BODY, 16, 16, 16, 32, 8, 12, 4),
                new Box(Part.ARM, 40, 16, 40, 32, arm, 12, 4),
                new Box(Part.ARM, 32, 48, 48, 48, arm, 12, 4),
                new Box(Part.LEG, 0, 16, 0, 32, 4, 12, 4),
                new Box(Part.LEG, 16, 48, 0, 48, 4, 12, 4)};
    }

    private static Face[] faces(int u, int v, Box b) {
        int w = b.w, h = b.h, d = b.d;
        return new Face[]{
                new Face(u + d, v + d, w, h, FRONT),
                new Face(u + 2 * d + w, v + d, w, h, BACK),
                new Face(u, v + d, d, h, RIGHT),
                new Face(u + d + w, v + d, d, h, LEFT),
                new Face(u + d, v, w, d, TOP),
                new Face(u + d + w, v, w, d, BOTTOM)};
    }

    public static int[] warp(int[] skin, int stage, int variant, boolean slim, Assets assets) {
        int[] out = skin.clone();
        if (stage <= 0) {
            return out;
        }
        int seed = 0;
        for (Box box : boxes(slim)) {
            seed++;
            for (int hat = 0; hat < 2; hat++) {
                for (Face face : faces(hat == 1 ? box.hatU : box.u, hat == 1 ? box.hatV : box.v, box)) {
                    // Las dos capas usan la misma semilla para que las manchas coincidan.
                    Random random = new Random(seed * 31L + face.side * 7L + variant * 101L);
                    if (stage == 1) {
                        glitch(skin, out, face, random, assets);
                    } else {
                        corrupt(out, box, face, random, stage, assets);
                    }
                    if (stage >= 2 && box.part == Part.HEAD && face.side == FRONT) {
                        eyes(out, face, hat == 1, assets);
                    }
                }
            }
        }
        return out;
    }

    /** Grietas suaves y franjas de dos píxeles desplazadas. */
    private static void glitch(int[] skin, int[] out, Face f, Random random, Assets assets) {
        int shift = 0;
        for (int y = 0; y < f.h; y++) {
            if (y % 2 == 0) {
                shift = random.nextFloat() < 0.4f ? (random.nextBoolean() ? 1 : -1) : 0;
            }
            for (int x = 0; x < f.w; x++) {
                int c = skin[(f.y + y) * 64 + f.x + Math.floorMod(x + shift, f.w)];
                int crack = assets.crack[(y + 2) % 16 * 16 + (x + 4) % 16];
                out[(f.y + y) * 64 + f.x + x] = blend(c, crack, 0.5f);
            }
        }
    }

    private static void corrupt(int[] out, Box box, Face f, Random random, int stage, Assets assets) {
        for (int y = 0; y < f.h; y++) {
            // Altura dentro del miembro: las caras de arriba y abajo cuentan como sus extremos.
            int high = f.side == TOP ? 0 : f.side == BOTTOM ? box.h - 1 : y;
            for (int x = 0; x < f.w; x++) {
                int i = (f.y + y) * 64 + f.x + x;
                float roll = random.nextFloat();
                int c = blend(out[i], 0xFF141822, stage == 2 ? 0.12f : 0.25f);
                int vein = assets.vein[y % 16 * 16 + x % 16], sculk = assets.sculk[y % 16 * 16 + x % 16];
                if (stage == 2) {
                    if (box.part != Part.HEAD && roll < 0.8f) {
                        c = blend(c, vein, 1);
                    }
                } else {
                    float chance = switch (box.part) {
                        case ARM -> high > 5 ? 1 : 0.15f + high * 0.12f;
                        case LEG -> high > 8 ? 1 : high * 0.06f;
                        case BODY -> 0.75f - Math.abs(x - high * 0.6f) * 0.3f;
                        case HEAD -> {
                            int side = switch (f.side) {
                                case LEFT -> 8;
                                case RIGHT -> 0;
                                case BACK -> 7 - x;
                                default -> x;
                            };
                            yield side > 4 ? 0.2f + (side - 4) * 0.25f : 0;
                        }
                    };
                    if (box.part == Part.BODY) {
                        c = blend(c, vein, 1);
                    }
                    if (roll < chance) {
                        c = blend(c, sculk, 1);
                    }
                }
                out[i] = c;
            }
        }
    }

    private static void eyes(int[] out, Face f, boolean hat, Assets assets) {
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int c = assets.eyes[y * 8 + x], i = (f.y + y) * 64 + f.x + x;
                if (c >>> 24 > 30 && (!hat || out[i] >>> 24 > 30)) {
                    out[i] = c | 0xFF000000;
                }
            }
        }
    }

    /** Mezcla {@code top} sobre {@code base} y conserva la transparencia de {@code base}. */
    static int blend(int base, int top, float strength) {
        float a = (top >>> 24) / 255f * strength;
        if (base >>> 24 == 0 || a <= 0) {
            return base;
        }
        int r = Math.round((base >> 16 & 255) * (1 - a) + (top >> 16 & 255) * a);
        int g = Math.round((base >> 8 & 255) * (1 - a) + (top >> 8 & 255) * a);
        int b = Math.round((base & 255) * (1 - a) + (top & 255) * a);
        return base & 0xFF000000 | r << 16 | g << 8 | b;
    }
}
