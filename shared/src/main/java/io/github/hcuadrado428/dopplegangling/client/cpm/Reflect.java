package io.github.hcuadrado428.dopplegangling.client.cpm;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Acceso a las clases de Customizable Player Models sin depender de él para compilar.
 * Cada miembro se busca una sola vez.
 */
final class Reflect {
    private record Key(Class<?> type, String name, int args) {
    }

    private static final Map<Key, Method> METHODS = new ConcurrentHashMap<>();
    private static final Map<Key, Field> FIELDS = new ConcurrentHashMap<>();

    private Reflect() {
    }

    static Class<?> type(String name) throws ReflectiveOperationException {
        return Class.forName("com.tom." + name);
    }

    /** Llama a un método por su nombre y su número de parámetros, sea público o no. */
    static Object call(Object target, String name, Object... args) throws ReflectiveOperationException {
        return method(target.getClass(), name, args.length).invoke(target, args);
    }

    static Object callStatic(Class<?> type, String name, Object... args) throws ReflectiveOperationException {
        return method(type, name, args.length).invoke(null, args);
    }

    static Object get(Object target, String name) throws ReflectiveOperationException {
        return field(target.getClass(), name).get(target);
    }

    static Object getStatic(Class<?> type, String name) throws ReflectiveOperationException {
        return field(type, name).get(null);
    }

    static float number(Object target, String name) throws ReflectiveOperationException {
        return field(target.getClass(), name).getFloat(target);
    }

    static void set(Object target, String name, Object value) throws ReflectiveOperationException {
        field(target.getClass(), name).set(target, value);
    }

    private static Method method(Class<?> type, String name, int args) throws NoSuchMethodException {
        Key key = new Key(type, name, args);
        Method known = METHODS.get(key);
        if (known == null) {
            known = findMethod(type, name, args);
            if (known == null) {
                throw new NoSuchMethodException(type.getName() + "." + name);
            }
            known.setAccessible(true);
            METHODS.put(key, known);
        }
        return known;
    }

    private static Method findMethod(Class<?> type, String name, int args) {
        if (type == null) {
            return null;
        }
        for (Method method : type.getDeclaredMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == args && !method.isBridge()) {
                return method;
            }
        }
        Method found = findMethod(type.getSuperclass(), name, args);
        for (Class<?> parent : type.getInterfaces()) {
            found = found == null ? findMethod(parent, name, args) : found;
        }
        return found;
    }

    private static Field field(Class<?> type, String name) throws NoSuchFieldException {
        Key key = new Key(type, name, -1);
        Field known = FIELDS.get(key);
        if (known == null) {
            for (Class<?> at = type; at != null && known == null; at = at.getSuperclass()) {
                for (Field field : at.getDeclaredFields()) {
                    if (field.getName().equals(name)) {
                        known = field;
                    }
                }
            }
            if (known == null) {
                throw new NoSuchFieldException(type.getName() + "." + name);
            }
            known.setAccessible(true);
            FIELDS.put(key, known);
        }
        return known;
    }
}
