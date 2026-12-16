package io.github.hcuadrado428.dopplegangling.core;

import java.util.Random;

/** Deforma una skin de 64x64 (ARGB) combinándola con texturas del propio juego. */
public final class SkinWarp {
    /** Versiones distintas de la fase 1, para que la imagen parpadee. */
    public static final int GLITCHES = 3;

    /** Texturas de 16x16 (ARGB). */
    public record Assets(int[] sculk, int[] crack) {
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
                        tear(out, box, face, random, stage, hat == 1, assets);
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

    /** Lo que hay en un píxel de la skin rasgada. */
    private static final int SKIN = 0, RIM = 1, FLESH = 2, BONE = 3, VEIN = 4, SHADOW = 5;
    private static final int BONE_COLOR = 0xFFD8CDB4, BLOOD = 0xFF3A0D14, DARK = 0xFF090A0F;

    /**
     * Trata la skin como un disfraz que se rompe: la piel pierde color y los desgarros dejan ver lo de debajo.
     * En la capa exterior los desgarros son agujeros, para que se rompa también la ropa.
     */
    private static void tear(int[] out, Box box, Face f, Random random, int stage, boolean hat, Assets assets) {
        int[][] map = new int[f.h][f.w];
        switch (box.part) {
            case HEAD -> head(map, f, stage);
            case BODY -> body(map, f, random, stage);
            case ARM -> limb(map, f, box, random, stage == 2 ? 10 : 5, stage, stage == 3);
            case LEG -> limb(map, f, box, random, stage == 2 ? 12 : 9, stage, false);
        }
        for (int y = 0; y < f.h; y++) {
            for (int x = 0; x < f.w; x++) {
                int i = (f.y + y) * 64 + f.x + x, kind = map[y][x];
                if (hat && (kind == FLESH || kind == BONE)) {
                    out[i] = 0;
                    continue;
                }
                int skin = pale(out[i], stage == 2 ? 0.3f : 0.5f);
                out[i] = switch (kind) {
                    case RIM -> blend(darken(skin, 0.45f), BLOOD, 0.55f);
                    case FLESH -> blend(DARK, assets.sculk[y % 16 * 16 + x % 16], 0.5f);
                    case BONE -> (y + x) % 2 == 0 ? BONE_COLOR : darken(BONE_COLOR, 0.82f);
                    case VEIN -> blend(skin, 0xFF14222E, 0.62f);
                    case SHADOW -> darken(skin, 0.55f);
                    default -> skin;
                };
            }
        }
    }

    private static final String[][] FACES = {
            // fase 2: cuencas hundidas, lágrimas negras y sonrisa forzada
            {"........", "...v....", ".ss..ss.", "sFFssFFs", "sFFssFFs", ".v....v.", "rFBFBFBr", ".rrrrrr."},
            // fase 3: cuencas enormes, frente abierta y mejillas rasgadas
            {"...r....", "..rFr...", "sssr.sss", "FFFssFFF", "FFFssFFF", "sFFssFFs", "r.v..v.r", "BFr..rFB"}};
    /** Lado de la cara, con el frente a la izquierda: la sonrisa sigue por la mejilla. */
    private static final String[][] CHEEKS = {
            {"........", "........", "........", "s.......", "s.......", "........", "rr......", "........"},
            {"........", "....r...", "r..rFr..", "Fr..r...", "Fr......", "rrrr....", "FBFBFr..", "BFBFFFr."}};

    private static void head(int[][] map, Face f, int stage) {
        if (f.side == FRONT || f.side == LEFT || f.side == RIGHT) {
            String[] rows = (f.side == FRONT ? FACES : CHEEKS)[stage - 2];
            for (int y = 0; y < f.h; y++) {
                for (int x = 0; x < f.w; x++) {
                    map[y][x] = kind(rows[y].charAt(f.side == RIGHT ? f.w - 1 - x : x));
                }
            }
        } else if (stage == 3 && f.side == TOP) {
            for (int[] p : new int[][]{{3, 7}, {3, 6}, {4, 5}, {4, 4}, {5, 3}}) {
                map[p[1]][p[0]] = p[1] > 4 ? FLESH : RIM;
            }
        } else if (stage == 3 && f.side == BACK) {
            for (int[] p : new int[][]{{3, 5, RIM}, {4, 5, RIM}, {3, 6, FLESH}, {4, 6, FLESH}, {2, 6, RIM}, {5, 6, RIM}, {3, 7, BONE}, {4, 7, BONE}, {2, 7, FLESH}, {5, 7, FLESH}}) {
                map[p[1]][p[0]] = p[2];
            }
        }
    }

    private static int kind(char c) {
        return switch (c) {
            case 'r' -> RIM;
            case 'F' -> FLESH;
            case 'B' -> BONE;
            case 'v' -> VEIN;
            case 's' -> SHADOW;
            default -> SKIN;
        };
    }

    private static final String[] CHEST = {
            "...rr...", "..rFFr..", ".rFFFFr.", ".BBFFBBr", "rFFBBFFr", "rBBFFBB.", ".FFBBFFr", ".rBFFBr.", "..FFFFr.", "..rFFr..", "...rFr..", "....r..."};
    private static final String[] SPINE = {
            "...rr...", "..rBBr..", "..FFFF..", "..rBBFr.", "..FFFFr.", ".rFBBF..", "..FFFF..", "..rBBr..", "..rFFr..", "...BBr..", "...rr...", "........"};

    private static void body(int[][] map, Face f, Random random, int stage) {
        if (f.side == FRONT || f.side == BACK) {
            if (stage == 3) {
                String[] rows = f.side == FRONT ? CHEST : SPINE;
                for (int y = 0; y < f.h; y++) {
                    for (int x = 0; x < f.w; x++) {
                        map[y][x] = kind(rows[y].charAt(x));
                    }
                }
            } else {
                // Grieta fina por el centro de la que salen venas.
                int x = 3;
                for (int y = 1; y < 9; y++) {
                    map[y][x] = y > 2 && y < 7 ? FLESH : RIM;
                    x = Math.max(2, Math.min(5, x + (random.nextInt(3) - 1)));
                }
                for (int i = 0; i < 5; i++) {
                    vein(map, random, 3 + i % 2, 2 + i, i % 2 == 0 ? -1 : 1, 1);
                }
            }
        } else if (f.side == LEFT || f.side == RIGHT) {
            vein(map, random, 1, 2, 1, 1);
            vein(map, random, 2, 11, -1, -1);
        }
    }

    /** Brazos y piernas: la piel cuelga en jirones a partir de {@code from} y las venas suben desde ahí. */
    private static void limb(int[][] map, Face f, Box box, Random random, int from, int stage, boolean bones) {
        if (f.side == TOP) {
            return;
        }
        if (f.side == BOTTOM) {
            for (int[] row : map) {
                java.util.Arrays.fill(row, from < box.h ? FLESH : SHADOW);
            }
            return;
        }
        for (int x = 0; x < f.w; x++) {
            int edge = from + random.nextInt(stage == 3 ? 4 : 2) - (x % 2);
            for (int y = Math.max(0, edge); y < f.h; y++) {
                map[y][x] = y == edge ? RIM : FLESH;
            }
            if (bones && (f.side == FRONT || f.side == BACK)) {
                // Los dos huesos del antebrazo.
                for (int y = edge + 2; y < f.h - 1; y++) {
                    if (x == 1 || x == f.w - 1) {
                        map[y][x] = BONE;
                    }
                }
            }
            if (random.nextFloat() < (stage == 2 ? 0.6f : 0.4f)) {
                vein(map, random, x, Math.min(f.h, edge) - 1, random.nextBoolean() ? 1 : -1, -1);
            }
        }
    }

    /** Una vena que avanza en vertical y se desvía de vez en cuando. */
    private static void vein(int[][] map, Random random, int x, int y, int dx, int dy) {
        for (int left = 4 + random.nextInt(4); left > 0 && y >= 0 && y < map.length && x >= 0 && x < map[0].length; left--) {
            if (map[y][x] == SKIN) {
                map[y][x] = VEIN;
            }
            if (random.nextFloat() < 0.5f) {
                x += dx;
            } else {
                y += dy;
            }
        }
    }

    /** Altura en el cuerpo, de 0 (coronilla) a 32 (suelo), donde empieza cada parte. */
    private static int top(Part part) {
        return switch (part) {
            case HEAD -> 0;
            case BODY, ARM -> 8;
            case LEG -> 20;
        };
    }

    /**
     * Un disfraz que se acaba: se deshace por los pies, las manos y el borde de la ropa, y asoma la skin de verdad.
     *
     * @param progress de 0 (intacto) a 1
     */
    public static int[] fray(int[] skin, int[] real, float progress, boolean slim) {
        int[] out = skin.clone();
        int seed = 0;
        for (Box box : boxes(slim)) {
            seed++;
            if (box.part == Part.HEAD) {
                continue;
            }
            float depth = progress * (box.part == Part.BODY ? 4 : 8);
            for (int hat = 0; hat < 2; hat++) {
                for (Face f : faces(hat == 1 ? box.hatU : box.u, hat == 1 ? box.hatV : box.v, box)) {
                    if (f.side == TOP) {
                        continue;
                    }
                    for (int x = 0; x < f.w; x++) {
                        // Las dos capas de la skin se deshacen a la vez.
                        float line = depth - new Random(seed * 71L + f.side * 29L + x * 6287L).nextInt(4);
                        for (int y = 0; y < f.h; y++) {
                            int high = f.side == BOTTOM ? 0 : f.h - 1 - y, i = (f.y + y) * 64 + f.x + x;
                            if (high < line - 1) {
                                out[i] = real[i];
                            } else if (high < line + 1 && out[i] >>> 24 != 0) {
                                out[i] = blend(darken(out[i], 0.6f), BLOOD, 0.4f);
                            }
                        }
                    }
                }
            }
        }
        return out;
    }

    /**
     * Una skin que se derrite de arriba abajo y descubre otra.
     *
     * @param progress de 0 (solo {@code from}) a 1 (solo {@code to})
     */
    public static int[] melt(int[] from, int[] to, float progress, boolean slim) {
        int[] out = to.clone();
        int seed = 0;
        for (Box box : boxes(slim)) {
            seed++;
            for (int hat = 0; hat < 2; hat++) {
                for (Face f : faces(hat == 1 ? box.hatU : box.u, hat == 1 ? box.hatV : box.v, box)) {
                    for (int x = 0; x < f.w; x++) {
                        // Cada columna gotea a su ritmo.
                        int drip = new Random(seed * 131L + f.side * 17L + x * 7919L).nextInt(9);
                        float line = progress * 42 - drip;
                        for (int y = 0; y < f.h; y++) {
                            int high = top(box.part) + (f.side == TOP ? 0 : f.side == BOTTOM ? box.h - 1 : y);
                            int i = (f.y + y) * 64 + f.x + x;
                            if (high < line - 1.5f) {
                                continue;
                            }
                            // Por debajo de la línea, la piel vieja se escurre: se estira la fila de más arriba.
                            float near = high - line;
                            int smear = near < 4 && f.side != TOP && f.side != BOTTOM ? Math.max(0, y - (int) (4 - Math.max(0, near))) : y;
                            int old = from[(f.y + smear) * 64 + f.x + x];
                            if (old >>> 24 == 0) {
                                old = from[i];
                            }
                            if (near >= 4) {
                                out[i] = old;
                            } else if (old >>> 24 != 0) {
                                out[i] = blend(darken(old, near < 0 ? 0.35f : 0.6f + near * 0.1f), BLOOD, near < 0 ? 0.75f : 0.45f - near * 0.1f);
                            } else {
                                out[i] = old;
                            }
                        }
                    }
                }
            }
        }
        return out;
    }

    private static final String[] EMPTY_FACE = {
            "........", "........", "........", ".HH..HH.", ".HH..HH.", ".rr..rr.", "..HHHH..", "..rHHr.."};
    private static final String[] EMPTY_CHEST = {
            "...HH...", "..rHHr..", "..rHHr..", "..rHHHr.", ".rHHHHr.", "..HHHHr.", "..rHHHr.", "..rHHr..", "...HHr..", "...rH...", "....r...", "........"};

    /** La piel vacía que deja un disfraz: sin ojos, abierta por el pecho y llena de arrugas. */
    public static int[] shed(int[] skin, boolean slim) {
        int[] out = skin.clone();
        int seed = 0;
        for (Box box : boxes(slim)) {
            seed++;
            for (int hat = 0; hat < 2; hat++) {
                for (Face f : faces(hat == 1 ? box.hatU : box.u, hat == 1 ? box.hatV : box.v, box)) {
                    Random random = new Random(seed * 53L + f.side * 11L);
                    String[] holes = f.side != FRONT ? null : box.part == Part.HEAD ? EMPTY_FACE : box.part == Part.BODY ? EMPTY_CHEST : null;
                    boolean[][] creases = creases(f, random);
                    for (int y = 0; y < f.h; y++) {
                        for (int x = 0; x < f.w; x++) {
                            int i = (f.y + y) * 64 + f.x + x;
                            char hole = holes == null ? '.' : holes[y].charAt(x);
                            if (hole == 'H') {
                                // En la ropa es un agujero de verdad; en la piel, el hueco oscuro de dentro.
                                out[i] = hat == 1 ? 0 : y % 3 == 1 ? 0xFF1C0A0E : 0xFF0D0608;
                                continue;
                            }
                            int c = pale(out[i], 0.4f);
                            if (hole == 'r') {
                                c = blend(darken(c, 0.5f), BLOOD, 0.5f);
                            } else if (creases[y][x] && holes != EMPTY_FACE) {
                                c = darken(c, 0.7f);
                            } else if (y + 1 < f.h && creases[y + 1][x]) {
                                c = blend(c, 0xFFFFFFFF, 0.1f);
                            }
                            out[i] = c;
                        }
                    }
                }
            }
        }
        return out;
    }

    /** Pliegues cortos y torcidos. */
    private static boolean[][] creases(Face f, Random random) {
        boolean[][] out = new boolean[f.h][f.w];
        for (int i = 0; i < f.h / 2; i++) {
            int x = random.nextInt(f.w), y = random.nextInt(f.h), slope = random.nextInt(3) - 1;
            for (int left = 2 + random.nextInt(Math.max(1, f.w - 2)); left > 0 && x < f.w && y >= 0 && y < f.h; left--) {
                out[y][x++] = true;
                if (random.nextInt(3) == 0) {
                    y += slope;
                }
            }
        }
        return out;
    }

    private static int darken(int c, float f) {
        return c & 0xFF000000 | (int) ((c >> 16 & 255) * f) << 16 | (int) ((c >> 8 & 255) * f) << 8 | (int) ((c & 255) * f);
    }

    /** Quita color y enfría el tono, como piel sin sangre. */
    private static int pale(int c, float amount) {
        int gray = ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10;
        return blend(c, 0xFF000000 | (int) (gray * 0.92f) << 16 | (int) (gray * 0.97f) << 8 | gray, amount);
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
