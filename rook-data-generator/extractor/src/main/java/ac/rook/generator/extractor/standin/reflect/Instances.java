package ac.rook.generator.extractor.standin.reflect;

import org.jspecify.annotations.Nullable;
import sun.reflect.ReflectionFactory;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Map;

public final class Instances {

    private Instances() {}

    public static <T> T unconstructed(Class<T> type) {
        try {
            return type.cast(ReflectionFactory.getReflectionFactory()
                    .newConstructorForSerialization(type, Object.class.getDeclaredConstructor())
                    .newInstance());
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot make a " + type.getName(), exception);
        }
    }

    // each part goes to the component of its type, and every other component is null
    public static <T> T record(Class<T> type, Object... parts) {
        RecordComponent[] components = type.getRecordComponents();
        Class<?>[] types =
                Arrays.stream(components).map(RecordComponent::getType).toArray(Class<?>[]::new);
        @Nullable Object[] values = new Object[types.length];
        for (int index = 0; index < types.length; index++) {
            values[index] = Arrays.stream(parts)
                    .filter(types[index]::isInstance)
                    .findFirst()
                    .orElse(null);
        }
        try {
            Constructor<T> constructor = type.getDeclaredConstructor(types);
            constructor.setAccessible(true);
            return constructor.newInstance(values);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot make a " + type.getName(), exception);
        }
    }

    public static <T> T proxy(Class<T> type, Map<String, Object> values) {
        InvocationHandler handler = (proxy, method, arguments) -> {
            if (values.containsKey(method.getName())) {
                return values.get(method.getName());
            }
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, arguments);
            }
            Class<?> returned = method.getReturnType();
            return returned.isPrimitive() && returned != void.class
                    ? Array.get(Array.newInstance(returned, 1), 0)
                    : null;
        };
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }
}
