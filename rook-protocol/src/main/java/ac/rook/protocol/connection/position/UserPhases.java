/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.position;

import ac.rook.protocol.connection.ConnectionEvents;
import ac.rook.protocol.connection.Transport;
import ac.rook.protocol.connection.state.UserState;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.release.Protocol;

public final class UserPhases implements PhaseState {
    private final PositionPhases phases = new PositionPhases(Phase.HANDSHAKE, Phase.HANDSHAKE);
    private final Transport transport;
    private final UserState state;
    private final ConnectionEvents events;

    public UserPhases(Transport transport, UserState state, ConnectionEvents events) {
        this.transport = transport;
        this.state = state;
        this.events = events;
    }

    @Override
    public Phase phase(PacketFlow flow) {
        return phases.phase(flow);
    }

    @Override
    public void enter(PacketFlow flow, Phase phase) {
        Phase previous = phases.phase(flow);
        phases.enter(flow, phase);
        switch (flow) {
            case SERVERBOUND -> enteredByClient(previous, phase);
            case CLIENTBOUND -> enteredByServer(phase);
        }
    }

    private void enteredByClient(Phase previous, Phase phase) {
        if (previous == Phase.HANDSHAKE) {
            int protocol = transport.clientProtocol();
            if (protocol >= 0) {
                state.clientProtocol(Protocol.of(protocol));
            }
            events.dispatch(UserEvent.HANDSHAKE);
        } else if (phase == Phase.CONFIGURATION) {
            events.dispatch(UserEvent.CONFIGURATION);
        }
    }

    // vanilla's client drops its level when the configuration starts
    private void enteredByServer(Phase phase) {
        if (phase == Phase.CONFIGURATION) {
            state.entityTypes().clear();
        }
    }
}
