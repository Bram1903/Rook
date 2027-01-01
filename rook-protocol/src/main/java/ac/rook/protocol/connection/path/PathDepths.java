/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.path;

import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.connection.hold.ConnectionHolds;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.packet.PacketStack;
import ac.rook.protocol.connection.state.ConnectionProtocols;

import java.util.Arrays;

public final class PathDepths {
    private final ConnectionUser user;
    private final ConnectionProtocols protocols;
    private final ConnectionHolds holds;
    private final PacketStack stack;
    private PathDepth[] depths = new PathDepth[0];

    public PathDepths(ConnectionUser user, ConnectionProtocols protocols, ConnectionHolds holds, PacketStack stack) {
        this.user = user;
        this.protocols = protocols;
        this.holds = holds;
        this.stack = stack;
    }

    public CurrentPacket next() {
        return stack.next();
    }

    public PathDepth enter() {
        int depth = stack.depth();
        if (depth == depths.length) {
            depths = Arrays.copyOf(depths, depth + 1);
            depths[depth] = new PathDepth(user, protocols, holds, stack.next());
        }
        stack.enter();
        return depths[depth];
    }

    public void leave() {
        stack.leave();
    }
}
