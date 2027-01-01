/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state.client;

import ac.rook.protocol.connection.state.ConnectionState;
import ac.rook.protocol.connection.state.StateChange;
import ac.rook.protocol.packet.Packet;

public final class BundleChange implements StateChange {

    // vanilla's client opens a bundle at a delimiter and closes it at the next
    @Override
    public void apply(Packet packet, ConnectionState state) {
        state.toggleBundle();
    }
}
