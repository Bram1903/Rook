/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.paper.injector;

import net.kyori.adventure.key.Key;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

// Paper's holder is a class of the server and not of its API, so it is reached by name once, as the plugin loads
public final class ChannelListenerHolder {
    private static final String HOLDER = "io.papermc.paper.network.ChannelInitializeListenerHolder";
    private static final String LISTENER = "io.papermc.paper.network.ChannelInitializeListener";

    private final Class<?> listener;
    private final Method add;
    private final Method remove;

    private ChannelListenerHolder(Class<?> listener, Method add, Method remove) {
        this.listener = listener;
        this.add = add;
        this.remove = remove;
    }

    public static @Nullable ChannelListenerHolder find(ClassLoader loader) {
        try {
            Class<?> holder = Class.forName(HOLDER, true, loader);
            Class<?> listener = Class.forName(LISTENER, true, loader);
            return new ChannelListenerHolder(
                    listener,
                    holder.getMethod("addListener", Key.class, listener),
                    holder.getMethod("removeListener", Key.class));
        } catch (ClassNotFoundException | NoSuchMethodException missing) {
            return null;
        }
    }

    public void add(Key key, InvocationHandler handler) {
        Object proxy = Proxy.newProxyInstance(listener.getClassLoader(), new Class<?>[] {listener}, handler);
        call(add, key, proxy);
    }

    public void remove(Key key) {
        call(remove, key);
    }

    private static void call(Method method, Object... arguments) {
        try {
            method.invoke(null, arguments);
        } catch (IllegalAccessException | InvocationTargetException thrown) {
            throw new IllegalStateException(
                    "Failed to call ChannelInitializeListenerHolder." + method.getName(), thrown);
        }
    }
}
