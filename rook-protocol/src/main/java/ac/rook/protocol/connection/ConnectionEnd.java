/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection;

import ac.rook.protocol.connection.packet.PacketStack;
import ac.rook.protocol.event.packet.context.Origin;
import org.jspecify.annotations.Nullable;

public final class ConnectionEnd {
    private final PacketStack stack;
    private Origin disconnectedBy = Origin.CLIENT;
    private volatile boolean stopped;
    private volatile boolean ended;
    private boolean closedByTransport;
    private boolean detached;
    private @Nullable String closedFor;

    public ConnectionEnd(PacketStack stack) {
        this.stack = stack;
    }

    public boolean stopped() {
        return stopped;
    }

    // only the user's thread ends a connection, and only the first end is dispatched
    public boolean end() {
        if (ended) {
            return false;
        }
        ended = true;
        stopped = true;
        return true;
    }

    public boolean ended() {
        return ended;
    }

    public void detach() {
        detached = true;
    }

    public boolean detached() {
        return detached;
    }

    void closedFor(String sent) {
        closedFor = sent;
    }

    @Nullable
    String closedFor() {
        return closedFor;
    }

    public void transportClosed() {
        closedByTransport = true;
    }

    public boolean closedByTransport() {
        return closedByTransport;
    }

    public void disconnecting() {
        disconnectedBy = stack.top().origin();
    }

    public Origin endedBy() {
        return disconnectedBy;
    }
}
