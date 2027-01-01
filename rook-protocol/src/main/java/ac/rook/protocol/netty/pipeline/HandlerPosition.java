/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline;

import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.netty.HandlerLogger;
import ac.rook.protocol.netty.pipeline.lookup.PositionLookup;
import ac.rook.protocol.netty.pipeline.rule.PositionRule;
import ac.rook.protocol.netty.pipeline.rule.PositionWalk;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.function.Function;

// a handler of Rook's stands where bytes are whole packets of the server's protocol, ahead of PacketEvents
public final class HandlerPosition {
    // put back a few times at most, so two libraries that each want the same position never take it in turns for ever
    private static final int MAX_PUT_BACK = 16;
    // packets in position, so only a handler displaced again within a few checks is in a fight
    private static final int PACKETS_IN_POSITION = 1024;
    private static final int CHECKS_IN_POSITION = 4;
    private static final int MAX_PUT_AHEAD = 4;

    private final ChannelPipeline pipeline;
    private final String name;
    private final Function<Connection, PositionLookup> lookups;
    private final HandlerLogger logger;
    private final PositionWalk walk;
    private final Runnable changed;
    private final Runnable putAheadLater = this::putAheadNow;
    private @Nullable PositionLookup lookup;
    private @Nullable Connection connection;
    private @Nullable ChannelHandler handler;
    private @Nullable ChannelHandlerContext own;
    private @Nullable ChannelHandlerContext server;
    private int timesPutBack;
    private int packetsInPosition;
    private int timesPutAhead;
    private boolean putAheadDue;
    private boolean exhausted;

    HandlerPosition(ChannelPipeline pipeline, PositionRule rule, PositionChecks checks) {
        this.pipeline = pipeline;
        this.name = rule.name();
        this.lookups = checks.lookups();
        this.logger = checks.logger();
        this.walk = new PositionWalk(rule);
        this.changed = checks.changed();
    }

    public void add(ChannelHandler handler, String serverName, Connection connection) {
        PositionLookup lookup = lookups.apply(connection);
        ChannelHandlerContext server = Objects.requireNonNull(pipeline.context(serverName));
        walk.start(null, server);
        lookup.walk(pipeline, walk);
        pipeline.addBefore(walk.target().name(), name, handler);
        ChannelHandlerContext context = Objects.requireNonNull(pipeline.context(handler));
        this.lookup = lookup;
        this.connection = connection;
        this.handler = handler;
        this.own = context;
        this.server = server;
        lookup.update(context, server);
    }

    public boolean check() {
        ChannelHandlerContext context = own;
        ChannelHandlerContext server = this.server;
        PositionLookup lookup = this.lookup;
        if (context == null || server == null || lookup == null || exhausted) {
            return false;
        }
        if (!context.isRemoved() && !server.isRemoved() && lookup.unchanged(context, server)) {
            return true;
        }
        return checkPipeline(lookup);
    }

    public boolean checkBeforeRead() {
        PositionLookup lookup = this.lookup;
        if (lookup != null) {
            lookup.beforeRead();
        }
        return check();
    }

    // a server's handler swapped in place is checked at once, so a handler added behind it is not taken for it
    public void checkServerSwap() {
        ChannelHandlerContext server = this.server;
        if (server != null && server.isRemoved()) {
            check();
        }
    }

    // a change far from the position, as a translator moving its handlers, is checked at moments the server reports
    public void recheck() {
        PositionLookup lookup = this.lookup;
        if (lookup != null && own != null && !exhausted) {
            checkPipeline(lookup);
        }
    }

    public void onPacket() {
        PositionLookup lookup = this.lookup;
        if (lookup != null) {
            lookup.onPacket();
            if (lookup.exact()) {
                countInPosition(1);
            }
        }
    }

    public String name() {
        return name;
    }

    public @Nullable ChannelHandlerContext context() {
        return own;
    }

    public @Nullable ChannelHandlerContext server() {
        return server;
    }

    // a context is one handler at one position in one pipeline, so contexts are compared by reference
    @SuppressWarnings("ReferenceEquality")
    public boolean isAt(ChannelHandlerContext context) {
        return own == context;
    }

    public void remove() {
        ChannelHandlerContext context = own;
        if (context != null && !context.isRemoved()) {
            pipeline.remove(context.name());
        }
    }

    private boolean checkPipeline(PositionLookup lookup) {
        ChannelHandlerContext server = updateServer(lookup);
        if (server == null) {
            return false;
        }
        walk(lookup, server);
        if (walk.inside() && !lookup.exact()) {
            countInPosition(PACKETS_IN_POSITION / CHECKS_IN_POSITION);
        }
        if (!walk.inside()) {
            ChannelHandlerContext displacing = walk.displacing();
            if (!putBack(walk.target())) {
                closeDisplaced(displacing);
                return false;
            }
            walk(lookup, server);
            if (!walk.inside()) {
                return false;
            }
        }
        if (!walk.atPreferred()) {
            putAhead();
        }
        lookup.update(Objects.requireNonNull(own), server);
        changed.run();
        return true;
    }

    private void walk(PositionLookup lookup, ChannelHandlerContext server) {
        walk.start(own, server);
        lookup.walk(pipeline, walk);
    }

    // a handler under the server's name is the server's, wherever another plugin added it again
    private @Nullable ChannelHandlerContext updateServer(PositionLookup lookup) {
        ChannelHandlerContext server = this.server;
        if (server == null) {
            return null;
        }
        if (!server.isRemoved()) {
            return server;
        }
        ChannelHandlerContext named = pipeline.context(server.name());
        ChannelHandlerContext found = named != null ? named : lookup.replacement(server);
        if (found == null || found.isRemoved() || HandlerNames.ALL.contains(found.name())) {
            return null;
        }
        this.server = found;
        return found;
    }

    private void countInPosition(int packets) {
        if (timesPutBack > 0) {
            packetsInPosition += packets;
            if (packetsInPosition >= PACKETS_IN_POSITION) {
                timesPutBack = 0;
                packetsInPosition = 0;
            }
        }
    }

    private boolean putBack(ChannelHandlerContext target) {
        if (timesPutBack == MAX_PUT_BACK) {
            exhausted = true;
            return false;
        }
        move(target);
        timesPutBack++;
        packetsInPosition = 0;
        return true;
    }

    // a decoder moved toward the socket is not passed by the packet that found it, so it moves once that has gone on
    private void putAhead() {
        if (!putAheadDue && timesPutAhead <= MAX_PUT_AHEAD) {
            putAheadDue = true;
            pipeline.channel().eventLoop().execute(putAheadLater);
        }
    }

    private void putAheadNow() {
        putAheadDue = false;
        PositionLookup lookup = this.lookup;
        Connection connection = this.connection;
        if (lookup == null || connection == null || own == null || exhausted || timesPutAhead > MAX_PUT_AHEAD) {
            return;
        }
        ChannelHandlerContext server = updateServer(lookup);
        if (server == null) {
            return;
        }
        walk(lookup, server);
        ChannelHandlerContext ahead = walk.preferredAhead();
        if (!walk.inside() || walk.atPreferred() || ahead == null) {
            return;
        }
        if (timesPutAhead == MAX_PUT_AHEAD) {
            logger.failedMoveAhead(connection, name, ahead.name(), MAX_PUT_AHEAD);
            timesPutAhead++;
            return;
        }
        move(ahead);
        timesPutAhead++;
        lookup.update(Objects.requireNonNull(own), server);
        changed.run();
    }

    private void move(ChannelHandlerContext target) {
        ChannelHandler moved = Objects.requireNonNull(handler);
        ChannelHandlerContext context = own;
        if (context != null && !context.isRemoved()) {
            pipeline.remove(moved);
        }
        pipeline.addBefore(target.name(), name, moved);
        own = Objects.requireNonNull(pipeline.context(moved));
    }

    // no connection goes on without Rook, so one whose position another handler keeps displacing is closed
    private void closeDisplaced(@Nullable ChannelHandlerContext displacing) {
        Connection connection = this.connection;
        if (connection == null) {
            return;
        }
        String reason = displacing == null
                ? name + " was removed " + MAX_PUT_BACK + " times"
                : displacing.name() + " (" + displacing.handler().getClass().getName() + ") displaced " + name + " "
                        + MAX_PUT_BACK + " times";
        logger.closedDisplaced(connection, reason);
        connection.close(reason);
    }
}
