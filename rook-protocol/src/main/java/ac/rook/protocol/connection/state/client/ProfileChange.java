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
import ac.rook.protocol.packet.login.clientbound.LoginFinished;

public final class ProfileChange implements StateChange {

    @Override
    public void apply(Packet packet, ConnectionState state) {
        if (packet instanceof LoginFinished finished && packet.values().check()) {
            state.profile(finished.profile().name(), finished.profile().id());
        }
    }
}
