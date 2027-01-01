/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline.lookup;

import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.netty.HandlerLogger;
import io.netty.channel.ChannelPipeline;
import org.jspecify.annotations.Nullable;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.function.Function;

// a field of netty's own is no promise, as a later netty may rename it and a server may reject a private lookup
public final class PositionLookupFactory {
    static final String NEXT = "next";
    static final String PREVIOUS = "prev";
    private static final String PACKAGE = "io.netty.channel.";
    private static final String CONTEXT = "AbstractChannelHandlerContext";

    public Function<Connection, PositionLookup> lookups(HandlerLogger logger) {
        if (find(NEXT) != null && find(PREVIOUS) != null) {
            return connection -> new LinkLookup();
        }
        logger.linkUnreadable(CONTEXT + "." + NEXT);
        return ListLookup::new;
    }

    static VarHandle link(String field) {
        VarHandle link = find(field);
        if (link == null) {
            throw new IllegalStateException("Cannot read " + CONTEXT + "." + field + " in this netty");
        }
        return link;
    }

    private static @Nullable VarHandle find(String name) {
        try {
            Class<?> context = Class.forName(PACKAGE + CONTEXT, false, ChannelPipeline.class.getClassLoader());
            return MethodHandles.privateLookupIn(context, MethodHandles.lookup())
                    .findVarHandle(context, name, context);
        } catch (ReflectiveOperationException | SecurityException unreadable) {
            return null;
        }
    }
}
