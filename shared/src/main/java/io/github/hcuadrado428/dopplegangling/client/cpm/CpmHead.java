package io.github.hcuadrado428.dopplegangling.client.cpm;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.hcuadrado428.dopplegangling.Owner;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/** Busca la cabeza de un modelo. Se toma por cabeza la pieza más grande de las que se mueven con ella. */
public final class CpmHead {
    private static final float PIXEL = 1 / 16f;
    private static final float MIN_SCALE = 0.25f, MAX_SCALE = 4;
    /** Hasta dónde se separa una careta de la cara para no atravesar un hocico, en píxeles de la careta. */
    private static final float MAX_PUSH = 4;
    private static final Map<Object, Map<Object, Joint>> JOINTS = new WeakHashMap<>();

    /** Una pieza visible, con su sitio respecto al cuerpo y sus medidas en píxeles. */
    record Box(Matrix4f place, Vector3f from, Vector3f size, Object cube) {
        /** Se mide ya colocada, porque una pieza puede estar agrandada. */
        float volume() {
            Vector3f scale = place.getScale(new Vector3f());
            return size.x * scale.x * size.y * scale.y * size.z * scale.z;
        }
    }

    /** Dónde se dobla una pieza y cuánto mide desde ahí, en píxeles. */
    record Joint(Vector3f at, float length) {
        /** El de un brazo normal: del hombro a la mano. */
        static final Joint NORMAL = new Joint(new Vector3f(), 10);
    }

    private CpmHead() {
    }

    /** Coloca una careta en la cara de un modelo. @return {@code false} si el jugador no tiene modelo o no se le encuentra la cabeza */
    public static boolean place(Player player, PoseStack pose) {
        Object model = CpmClient.modelOf(player);
        if (model == null) {
            return false;
        }
        try {
            Matrix4f face = face(boxes(model));
            if (face == null) {
                return false;
            }
            pose.last().pose().mul(face);
            pose.last().normal().mul(new Matrix3f().rotation(face.getNormalizedRotation(new Quaternionf())));
            return true;
        } catch (ReflectiveOperationException e) {
            CpmClient.fail(e);
            return false;
        }
    }

    /** Lo que hay que aplicar para que una careta hecha para una cabeza de 8x8x8 quede delante de la cara. */
    static Matrix4f face(List<Box> boxes) {
        Box head = largest(boxes);
        if (head == null) {
            return null;
        }
        Vector3f from = head.from, size = head.size;
        float scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, Math.min(size.x, size.y * 1.3f) / 8));
        Matrix4f inverse = head.place.invert(new Matrix4f());
        float front = from.z;
        for (Box box : boxes) {
            if (box != head) {
                front = Math.min(front, front(box, inverse, from, size));
            }
        }
        front = Math.max(front, from.z - MAX_PUSH * scale);
        // La careta está centrada en X, su centro queda a 4 píxeles del cuello y se apoya en una cara a 4 del centro.
        return new Matrix4f(head.place)
                .translate((from.x + size.x / 2) * PIXEL, (from.y + size.y / 2) * PIXEL, front * PIXEL)
                .scale(scale)
                .translate(0, 4 * PIXEL, 4 * PIXEL);
    }

    private static Box largest(List<Box> boxes) {
        Box largest = null;
        for (Box box : boxes) {
            if (box.volume() > 1 && (largest == null || box.volume() > largest.volume())) {
                largest = box;
            }
        }
        return largest;
    }

    /** Hasta dónde sobresale una pieza por delante de la cara, si está delante de ella. */
    private static float front(Box box, Matrix4f inverse, Vector3f from, Vector3f size) {
        Matrix4f toFace = new Matrix4f(inverse).mul(box.place);
        Vector3f center = toFace.transformPosition(new Vector3f(box.size).mul(0.5f).add(box.from).mul(PIXEL)).mul(16);
        if (center.x < from.x || center.x > from.x + size.x || center.y < from.y || center.y > from.y + size.y) {
            return from.z;
        }
        float front = from.z;
        for (int i = 0; i < 8; i++) {
            Vector3f corner = new Vector3f(i & 1, i >> 1 & 1, i >> 2 & 1).mul(box.size).add(box.from).mul(PIXEL);
            front = Math.min(front, toFace.transformPosition(corner).z * 16);
        }
        return front;
    }

    /** Las piezas visibles que se mueven con la cabeza, tal como están ahora respecto al cuerpo. */
    static List<Box> boxes(Object model) throws ReflectiveOperationException {
        Object part = part("HEAD");
        List<Box> boxes = new ArrayList<>();
        CpmWarp.Bend bend = CpmWarp.bend("HEAD");
        for (Object element : elements(model, part)) {
            Matrix4f place = new Matrix4f();
            Object scale = Reflect.call(model, "getScale");
            if (scale != null) {
                transform(place, Reflect.call(scale, "getRPos"), Reflect.call(scale, "getRRotation"));
                Vector3f s = vector(Reflect.call(scale, "getRScale"));
                place.scale(sane(s.x), sane(s.y), sane(s.z));
            }
            bend.move(place);
            transform(place, Reflect.call(element, "getPos"), Reflect.call(element, "getRot"));
            bend.stretch(place, joint(model, part).at);
            add(element, place, boxes);
        }
        return boxes;
    }

    private static Object part(String name) throws ReflectiveOperationException {
        return Reflect.getStatic(Reflect.type("cpm.shared.model.PlayerModelParts"), name);
    }

    private static List<Object> elements(Object model, Object part) throws ReflectiveOperationException {
        List<Object> elements = new ArrayList<>();
        Object root = Reflect.call(model, "getModelElementFor", part);
        if (root != null) {
            Reflect.call(root, "forEach", (Consumer<Object>) elements::add);
        }
        return elements;
    }

    private static void add(Object element, Matrix4f place, List<Box> boxes) throws ReflectiveOperationException {
        if ((boolean) Reflect.call(element, "doDisplay")) {
            boxes.add(new Box(place, new Vector3f(-4, -8, -4), new Vector3f(8, 8, 8), null));
        }
        // Igual que CPM: ocultar la pieza normal no oculta las que le han añadido.
        children(element, place, true, boxes);
    }

    /**
     * Alrededor de qué punto se dobla una pieza. En las normales es su origen, pero en un modelo más bajo o más ancho
     * el hombro o el cuello están donde empieza lo que se ve. Se calcula una vez, para que no dependa de la animación.
     */
    static Joint joint(Object model, Object part) throws ReflectiveOperationException {
        Map<Object, Joint> known = JOINTS.computeIfAbsent(model, key -> new HashMap<>());
        Joint joint = known.get(part);
        if (joint == null) {
            joint = Joint.NORMAL;
            List<Object> elements = elements(model, part);
            if (!elements.isEmpty() && !(boolean) Reflect.call(elements.get(0), "doDisplay")) {
                List<Box> boxes = new ArrayList<>();
                add(elements.get(0), new Matrix4f(), boxes);
                Box main = largest(boxes);
                if (main != null) {
                    // Los brazos y el cuerpo cuelgan; la cabeza se apoya.
                    boolean stands = part.toString().contains("HEAD") || part.toString().contains("HELMET");
                    Vector3f at = main.place.transformPosition(new Vector3f(main.from.x + main.size.x / 2, main.from.y + (stands ? main.size.y : 0),
                            main.from.z + main.size.z / 2).mul(PIXEL)).mul(16);
                    joint = new Joint(at, main.size.y);
                }
            }
            known.put(part, joint);
        }
        return joint;
    }

    static Joint joint(Object model, HumanoidArm arm) {
        try {
            return joint(model, part(arm == HumanoidArm.RIGHT ? "RIGHT_ARM" : "LEFT_ARM"));
        } catch (ReflectiveOperationException e) {
            CpmClient.fail(e);
            return Joint.NORMAL;
        }
    }

    private static void children(Object element, Matrix4f parent, boolean shown, List<Box> boxes) throws ReflectiveOperationException {
        if (!(Reflect.get(element, "children") instanceof List<?> children)) {
            return;
        }
        for (Object child : children) {
            if (Reflect.get(child, "itemRenderer") != null) {
                continue;
            }
            Matrix4f place = new Matrix4f(parent);
            transform(place, Reflect.get(child, "pos"), Reflect.get(child, "rotation"));
            Vector3f scale = vector(Reflect.get(child, "renderScale"));
            if (scale.x > 0 || scale.y > 0 || scale.z > 0) {
                place.scale(Math.max(scale.x, 0.01f), Math.max(scale.y, 0.01f), Math.max(scale.z, 0.01f));
            }
            boolean visible = shown && (boolean) Reflect.call(child, "doDisplay");
            if (visible) {
                Object cube = Reflect.call(child, "getCube");
                boxes.add(new Box(place, vector(Reflect.get(cube, "offset")),
                        vector(Reflect.get(cube, "size")).mul(vector(Reflect.get(cube, "meshScale"))), child));
            }
            children(child, place, visible, boxes);
        }
    }

    private static void transform(Matrix4f matrix, Object position, Object rotation) throws ReflectiveOperationException {
        Vector3f p = vector(position), r = vector(rotation);
        matrix.translate(p.mul(PIXEL)).rotate(new Quaternionf().rotationZYX(r.z, r.y, r.x));
    }

    private static Vector3f vector(Object v) throws ReflectiveOperationException {
        return v == null ? new Vector3f() : new Vector3f(Reflect.number(v, "x"), Reflect.number(v, "y"), Reflect.number(v, "z"));
    }

    private static float sane(float scale) {
        return scale < 0.1f || scale > 10 ? 1 : scale;
    }

    /** Si el modelo tiene su propio sitio para lo que se lleva en una mano. */
    static boolean placesItems(Object model, HumanoidArm arm) {
        try {
            Class<?> slots = Reflect.type("cpl.util.ItemSlot");
            Object slot = Reflect.getStatic(slots, arm == HumanoidArm.RIGHT ? "RIGHT_HAND" : "LEFT_HAND");
            return ((Map<?, ?>) Reflect.get(model, "itemTransforms")).keySet().stream().anyMatch(item -> {
                try {
                    return Reflect.get(item, "slot") == slot;
                } catch (ReflectiveOperationException e) {
                    return false;
                }
            });
        } catch (ReflectiveOperationException e) {
            CpmClient.fail(e);
            return false;
        }
    }

    /**
     * La cabeza de un modelo colocada como en una skin normal, para sacar de ella el color del pelo.
     *
     * @return 64x64 píxeles, o {@code null} si el modelo usa la cabeza de la skin o no se puede leer
     */
    public static int[] skin(Owner owner) {
        if (CpmClient.status(owner) != CpmClient.Status.READY) {
            return null;
        }
        Object model = CpmClient.modelOf(owner);
        try {
            Box head = largest(boxes(model));
            if (head == null || head.cube == null || (boolean) Reflect.get(head.cube, "singleTex") || Reflect.get(head.cube, "faceUVs") != null) {
                return null;
            }
            Object cube = Reflect.call(head.cube, "getCube");
            int[] out = new int[4096];
            int density = Math.abs((int) Reflect.get(cube, "texSize"));
            if (density == 0) {
                java.util.Arrays.fill(out, 0xFF000000 | (int) Reflect.get(cube, "rgb"));
                return out;
            }
            Class<?> sheets = Reflect.type("cpm.shared.model.TextureSheetType");
            Object texture = Reflect.call(model, "getTexture", Reflect.getStatic(sheets, "SKIN"), false);
            Object image = texture == null ? null : Reflect.call(texture, "getImage");
            if (image == null) {
                return null;
            }
            Vector3f size = vector(Reflect.get(cube, "size"));
            int w = (int) Math.ceil(size.x * density), h = (int) Math.ceil(size.y * density), d = (int) Math.ceil(size.z * density);
            int u = (int) Reflect.get(cube, "u") * density, v = (int) Reflect.get(cube, "v") * density;
            Sheet sheet = new Sheet((int[]) Reflect.call(image, "getData"), (int) Reflect.call(image, "getWidth"),
                    (int) Reflect.get(Reflect.call(texture, "getSize"), "x"));
            sheet.copy(u + d, v, w, d, out, 8, 0);
            sheet.copy(u, v + d, d, h, out, 0, 8);
            sheet.copy(u + d, v + d, w, h, out, 8, 8);
            sheet.copy(u + d + w, v + d, d, h, out, 16, 8);
            sheet.copy(u + 2 * d + w, v + d, w, h, out, 24, 8);
            return out;
        } catch (ReflectiveOperationException e) {
            CpmClient.fail(e);
            return null;
        }
    }

    /** La hoja de texturas de un modelo. Puede tener más resolución que sus coordenadas. */
    private record Sheet(int[] pixels, int width, int units) {
        void copy(int u, int v, int w, int h, int[] out, int toX, int toY) {
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 8; x++) {
                    int px = (int) ((u + (x + 0.5f) * w / 8) * width / units), py = (int) ((v + (y + 0.5f) * h / 8) * width / units);
                    int i = py * width + px;
                    out[(toY + y) * 64 + toX + x] = px >= 0 && px < width && i >= 0 && i < pixels.length ? pixels[i] : 0;
                }
            }
        }
    }
}
