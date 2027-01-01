/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.position;

import ac.rook.protocol.packet.table.PacketTables;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.Phase;

public interface PhaseState {

    void enter(PacketFlow flow, Phase phase);

    Phase phase(PacketFlow flow);

    default int table(PacketFlow flow) {
        return PacketTables.index(phase(flow), flow);
    }
}
