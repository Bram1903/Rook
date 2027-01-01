/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state.phase;

import ac.rook.protocol.connection.state.ConnectionState;
import ac.rook.protocol.connection.state.StateChange;
import ac.rook.protocol.packet.Packet;

// vanilla's client closes the connection at a disconnect, so whoever sent the last one that went on ended it
public final class DisconnectChange implements StateChange {

    @Override
    public void apply(Packet packet, ConnectionState state) {
        state.disconnecting();
    }
}
