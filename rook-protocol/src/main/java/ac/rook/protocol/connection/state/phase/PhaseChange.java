/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state.phase;

import ac.rook.protocol.connection.position.PhaseState;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.Phase;
import org.jspecify.annotations.Nullable;

public final class PhaseChange implements PhaseStateChange {
    private final @Nullable Phase clientbound;
    private final @Nullable Phase serverbound;

    private PhaseChange(@Nullable Phase clientbound, @Nullable Phase serverbound) {
        this.clientbound = clientbound;
        this.serverbound = serverbound;
    }

    public static PhaseChange clientbound(Phase phase) {
        return new PhaseChange(phase, null);
    }

    public static PhaseChange serverbound(Phase phase) {
        return new PhaseChange(null, phase);
    }

    public static PhaseChange both(Phase phase) {
        return new PhaseChange(phase, phase);
    }

    @Override
    public void apply(Packet packet, PhaseState phases) {
        enter(phases);
    }

    // ServerLoginPacketListenerImpl.handleLoginAcknowledgement: vanilla closes a client that acknowledges a phase the
    // server did not start
    void enter(PhaseState phases) {
        if (clientbound != null) {
            phases.enter(PacketFlow.CLIENTBOUND, clientbound);
        }
        if (serverbound != null && phases.phase(PacketFlow.CLIENTBOUND) == serverbound) {
            phases.enter(PacketFlow.SERVERBOUND, serverbound);
        }
    }
}
