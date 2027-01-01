/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.paper.injector;

import ac.rook.protocol.netty.ChannelInjector;
import io.netty.channel.Channel;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;

final class ChannelListenerProxy implements InvocationHandler {
    private final ChannelInjector injector;

    ChannelListenerProxy(ChannelInjector injector) {
        this.injector = injector;
    }

    // a proxy is equal to itself alone
    @Override
    @SuppressWarnings("ReferenceEquality")
    public @Nullable Object invoke(Object proxy, Method method, @Nullable Object @Nullable [] arguments) {
        return switch (method.getName()) {
            case "afterInitChannel" -> {
                if (arguments != null && arguments[0] instanceof Channel channel) {
                    injector.tryInject(channel);
                }
                yield null;
            }
            case "equals" -> arguments != null && proxy == arguments[0];
            case "hashCode" -> System.identityHashCode(proxy);
            case "toString" -> "Rook's channel listener";
            default -> throw new UnsupportedOperationException("Unknown method " + method.getName());
        };
    }
}
