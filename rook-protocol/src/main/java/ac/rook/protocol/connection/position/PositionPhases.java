/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.position;

import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.Phase;

// written on the connection's thread and read on any
final class PositionPhases implements PhaseState {
    private volatile Phase serverbound;
    private volatile Phase clientbound;

    PositionPhases(Phase serverbound, Phase clientbound) {
        this.serverbound = serverbound;
        this.clientbound = clientbound;
    }

    @Override
    public void enter(PacketFlow flow, Phase phase) {
        switch (flow) {
            case SERVERBOUND -> serverbound = phase;
            case CLIENTBOUND -> clientbound = phase;
        }
    }

    @Override
    public Phase phase(PacketFlow flow) {
        return flow == PacketFlow.SERVERBOUND ? serverbound : clientbound;
    }
}
