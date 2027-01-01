/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state.phase;

import ac.rook.protocol.connection.position.PhaseState;
import ac.rook.protocol.network.connection.ClientIntent;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.handshake.Intention;
import ac.rook.protocol.packet.type.Phase;

public final class IntentionChange implements PhaseStateChange {
    private final PhaseChange status = PhaseChange.both(Phase.STATUS);
    private final PhaseChange login = PhaseChange.both(Phase.LOGIN);

    // an intent the release does not name is unreadable, and vanilla closes the connection on it
    @Override
    public void apply(Packet packet, PhaseState phases) {
        if (!(packet instanceof Intention intention) || !packet.values().check()) {
            return;
        }
        ClientIntent intent = intention.intention();
        if (intent.equals(ClientIntent.STATUS)) {
            status.enter(phases);
        } else if (intent.equals(ClientIntent.LOGIN) || intent.equals(ClientIntent.TRANSFER)) {
            login.enter(phases);
        }
    }
}
