/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state.registry;

import ac.rook.protocol.connection.state.ConnectionState;
import ac.rook.protocol.connection.state.StateChange;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.user.pipeline.Position;

public final class FinishConfigurationChange implements StateChange {
    private final Position position;

    public FinishConfigurationChange(Position position) {
        this.position = position;
    }

    @Override
    public void apply(Packet packet, ConnectionState state) {
        state.finishConfiguration(position);
    }
}
