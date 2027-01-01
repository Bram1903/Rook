/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api;

import ac.rook.api.Rook;
import ac.rook.api.RookApi;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public final class ApiBinding {

    private ApiBinding() {}

    public static void bind(RookApi api) {
        invoke(method("init", RookApi.class), api);
    }

    public static void unbind() {
        invoke(method("shutdown"));
    }

    private static Method method(String name, Class<?>... parameters) {
        try {
            Method method = Rook.class.getDeclaredMethod(name, parameters);
            method.setAccessible(true); // package private, so no plugin but Rook can bind the API
            return method;
        } catch (NoSuchMethodException failure) {
            throw new IllegalStateException("Missing Rook." + name, failure);
        }
    }

    private static void invoke(Method method, Object... arguments) {
        try {
            method.invoke(null, arguments);
        } catch (IllegalAccessException | InvocationTargetException failure) {
            throw new IllegalStateException("Failed to call Rook." + method.getName(), failure);
        }
    }
}
