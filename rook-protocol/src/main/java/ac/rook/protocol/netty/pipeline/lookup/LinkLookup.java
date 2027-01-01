/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline.lookup;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import org.jspecify.annotations.Nullable;

import java.lang.invoke.VarHandle;

// the links every context has had since 4.0 are read where netty keeps them, which costs a few loads and makes nothing
@SuppressWarnings("ReferenceEquality")
final class LinkLookup implements PositionLookup {
    // the JIT folds a handle only from a static final field
    private static final VarHandle NEXT = PositionLookupFactory.link(PositionLookupFactory.NEXT);
    private static final VarHandle PREVIOUS = PositionLookupFactory.link(PositionLookupFactory.PREVIOUS);
    // a context replaced again before a look is followed this far, as netty points a replaced one at its successor
    private static final int MAX_REPLACED = 8;

    private @Nullable ChannelHandlerContext ownNext;
    private @Nullable ChannelHandlerContext ownPrevious;
    private @Nullable ChannelHandlerContext serverPrevious;
    private @Nullable ChannelHandlerContext serverNext;

    LinkLookup() {}

    @Override
    public void walk(ChannelPipeline pipeline, HandlerVisitor visitor) {
        ChannelHandlerContext at = pipeline.firstContext();
        while (at != null) {
            ChannelHandlerContext after = next(at);
            if (after == null) {
                return;
            }
            visitor.visit(at);
            at = after;
        }
    }

    // the server's next is watched too, as NeoForge adds a handler there that a codec swapped in place stands beside
    @Override
    public boolean unchanged(ChannelHandlerContext own, ChannelHandlerContext server) {
        return next(own) == ownNext
                && previous(own) == ownPrevious
                && previous(server) == serverPrevious
                && next(server) == serverNext;
    }

    @Override
    public void update(ChannelHandlerContext own, ChannelHandlerContext server) {
        ownNext = next(own);
        ownPrevious = previous(own);
        serverPrevious = previous(server);
        serverNext = next(server);
    }

    // read in vanilla 26.4: at the end of a phase a codec is added beside the server's and the server's is removed
    @Override
    public @Nullable ChannelHandlerContext replacement(ChannelHandlerContext removed) {
        ChannelHandlerContext replaced = replaced(removed);
        if (replaced != null) {
            return replaced;
        }
        ChannelHandlerContext before = serverPrevious;
        ChannelHandlerContext between = before == null ? null : next(before);
        return between != null && between != removed && !between.isRemoved() && next(between) == standing(serverNext)
                ? between
                : null;
    }

    // read in vanilla 26.3: the unpacker of bundles behind the codec takes itself out on the packet that ends play,
    // just ahead of the codec, and netty leaves a removed context its links
    private static @Nullable ChannelHandlerContext standing(@Nullable ChannelHandlerContext context) {
        ChannelHandlerContext at = context;
        for (int step = 0; at != null && at.isRemoved() && step < MAX_REPLACED; step++) {
            at = next(at);
        }
        return at;
    }

    // read in netty 4.0.23, 4.1.118 and 4.2.19: a replaced context links both ways to its replacement
    private static @Nullable ChannelHandlerContext replaced(ChannelHandlerContext removed) {
        ChannelHandlerContext at = removed;
        for (int step = 0; step < MAX_REPLACED; step++) {
            ChannelHandlerContext after = next(at);
            if (after == null || after != previous(at)) {
                return null;
            }
            if (!after.isRemoved()) {
                return after;
            }
            at = after;
        }
        return null;
    }

    @Override
    public @Nullable ChannelHandlerContext before(ChannelHandlerContext context) {
        return previous(context);
    }

    @Override
    public void onPacket() {}

    @Override
    public boolean exact() {
        return true;
    }

    @Override
    public void beforeRead() {}

    private static @Nullable ChannelHandlerContext next(ChannelHandlerContext context) {
        return (ChannelHandlerContext) NEXT.getVolatile(context);
    }

    private static @Nullable ChannelHandlerContext previous(ChannelHandlerContext context) {
        return (ChannelHandlerContext) PREVIOUS.getVolatile(context);
    }
}
