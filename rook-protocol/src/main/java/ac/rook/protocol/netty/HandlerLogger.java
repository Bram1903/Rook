/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty;

import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.log.LimitedLogger;
import ac.rook.protocol.netty.pipeline.lookup.ListLookup;
import ac.rook.protocol.packet.type.PacketFlow;

import java.util.logging.Level;
import java.util.logging.Logger;

public final class HandlerLogger {
    private static final int MAX_LINES = 20;

    private final LimitedLogger exceptions;
    private final LimitedLogger positions;
    private final LimitedLogger locals;
    private final LimitedLogger viaVersions;
    private final LimitedLogger links;

    public HandlerLogger(Logger logger) {
        this.exceptions = new LimitedLogger(logger, MAX_LINES);
        this.positions = new LimitedLogger(logger, MAX_LINES);
        this.locals = new LimitedLogger(logger, 1);
        this.viaVersions = new LimitedLogger(logger, 1);
        this.links = new LimitedLogger(logger, 1);
    }

    public void failedRead(String handler, Connection connection, PacketFlow flow, RuntimeException thrown) {
        exceptions.log(
                Level.SEVERE, thrown, () -> "Failed to read a " + flow + " packet of " + connection + " in " + handler);
    }

    public void closedReleased(Connection connection, PacketFlow flow) {
        exceptions.log(
                Level.SEVERE, () -> "Closed " + connection + " after an exception left a " + flow + " packet released");
    }

    public void closedDisplaced(Connection connection, String reason) {
        positions.log(Level.WARNING, () -> "Closed " + connection + " after " + reason);
    }

    public void failedMoveAhead(Connection connection, String handler, String ahead, int tries) {
        positions.log(
                Level.FINE,
                () -> "Failed to move " + handler + " of " + connection + " ahead of " + ahead + " after " + tries
                        + " tries");
    }

    public void ignoredLocal() {
        locals.log(Level.INFO, () -> "Skipped a local channel, which carries no bytes");
    }

    public void viaVersionTooOld() {
        viaVersions.log(Level.WARNING, () -> "Failed to read client versions: ViaVersion is older than 5.7.1");
    }

    public void linkUnreadable(String field) {
        links.log(
                Level.WARNING,
                () -> "Failed to read " + field + ", checking pipelines every " + ListLookup.CHECK_INTERVAL
                        + " packets");
    }
}
