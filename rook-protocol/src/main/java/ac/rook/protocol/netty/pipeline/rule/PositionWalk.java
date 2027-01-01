/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline.rule;

import ac.rook.protocol.netty.pipeline.lookup.HandlerVisitor;
import io.netty.channel.ChannelHandlerContext;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

@SuppressWarnings("ReferenceEquality")
public final class PositionWalk implements HandlerVisitor {
    private static final int NONE = -1;

    private final PositionRule rule;
    private @Nullable ChannelHandlerContext own;
    private @Nullable ChannelHandlerContext server;
    private @Nullable ChannelHandlerContext preferred;
    private @Nullable ChannelHandlerContext displacing;
    private @Nullable ChannelHandlerContext previous;
    private @Nullable ChannelHandlerContext beforeServer;
    private int index;
    private int ownAt;
    private int serverAt;
    private int outerAt;
    private int preferredAt;

    public PositionWalk(PositionRule rule) {
        this.rule = rule;
    }

    public void start(@Nullable ChannelHandlerContext own, ChannelHandlerContext server) {
        this.own = own;
        this.server = server;
        this.preferred = null;
        this.displacing = null;
        this.previous = null;
        this.beforeServer = null;
        this.index = 0;
        this.ownAt = NONE;
        this.serverAt = NONE;
        this.outerAt = NONE;
        this.preferredAt = NONE;
    }

    // a handler of PacketEvents counts only between the last outer handler and the server's codec
    @Override
    public void visit(ChannelHandlerContext context) {
        if (context == own) {
            ownAt = index;
        } else if (context == server) {
            serverAt = index;
            beforeServer = previous;
        } else if (rule.outer(context.name())) {
            outerAt = index;
            preferred = null;
            preferredAt = NONE;
            if (ownAt != NONE) {
                displacing = context;
            }
        } else if (serverAt == NONE && preferred == null && rule.aheadOf(context.name())) {
            preferred = context;
            preferredAt = index;
        }
        previous = context;
        index++;
    }

    public boolean inside() {
        return ownAt != NONE && ownAt > outerAt && serverAt > ownAt;
    }

    public boolean atPreferred() {
        if (rule.atServer()) {
            return beforeServer == own;
        }
        return preferred == null || ownAt < preferredAt;
    }

    public @Nullable ChannelHandlerContext preferredAhead() {
        if (rule.atServer()) {
            return atPreferred() ? null : server;
        }
        return preferred;
    }

    // Rook stands right before the first handler of PacketEvents inside, and else right before the server's
    public ChannelHandlerContext target() {
        ChannelHandlerContext first = preferred;
        return first != null ? first : Objects.requireNonNull(server);
    }

    public @Nullable ChannelHandlerContext displacing() {
        if (displacing != null) {
            return displacing;
        }
        return ownAt != NONE && serverAt != NONE && serverAt < ownAt ? server : null;
    }
}
