/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state;

import ac.rook.protocol.connection.position.PhaseState;
import ac.rook.protocol.connection.recording.snapshot.SnapshotRule;
import ac.rook.protocol.connection.state.phase.PhaseStateChange;
import ac.rook.protocol.packet.Packet;
import org.jspecify.annotations.Nullable;

public record PacketChanges(
        @Nullable PhaseStateChange phases,
        @Nullable StateChange state,
        @Nullable SnapshotRule snapshot) {
    public static final PacketChanges NONE = new PacketChanges(null, null, null);

    public void prepare(Packet packet, ConnectionState state) {
        if (this.state != null) {
            this.state.prepare(packet, state);
        }
    }

    public void apply(Packet packet, PhaseState phases, ConnectionState state) {
        if (this.phases != null) {
            this.phases.apply(packet, phases);
        }
        if (this.state != null) {
            this.state.apply(packet, state);
        }
    }
}
