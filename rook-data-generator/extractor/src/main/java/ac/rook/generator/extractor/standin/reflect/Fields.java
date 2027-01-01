package ac.rook.generator.extractor.standin.reflect;

import org.jspecify.annotations.Nullable;

import java.lang.reflect.Field;

public final class Fields {

    private Fields() {}

    public static @Nullable Object get(@Nullable Object target, Class<?> owner, String name) {
        try {
            return field(owner, name).get(target);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot read " + owner.getName() + "." + name, exception);
        }
    }

    public static void set(Object target, Class<?> owner, String name, Object value) {
        try {
            field(owner, name).set(target, value);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot set " + owner.getName() + "." + name, exception);
        }
    }

    public static Class<?> type(Class<?> owner, String name) {
        return field(owner, name).getType();
    }

    private static Field field(Class<?> owner, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException exception) {
            throw new IllegalStateException(owner.getName() + " has no field " + name, exception);
        }
    }
}
