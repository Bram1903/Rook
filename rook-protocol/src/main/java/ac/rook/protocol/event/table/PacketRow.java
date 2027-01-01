/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.table;

import ac.rook.protocol.connection.state.PacketChanges;
import ac.rook.protocol.packet.type.PacketType;

public final class PacketRow {
    private final PacketType<?> type;
    private final StageListeners listeners;
    private final PacketChanges changes;
    private final boolean listened;

    PacketRow(PacketType<?> type, StageListeners listeners, PacketChanges changes) {
        this.type = type;
        this.listeners = listeners;
        this.changes = changes;
        this.listened = listeners.any();
    }

    public PacketType<?> type() {
        return type;
    }

    public StageListeners listeners() {
        return listeners;
    }

    public PacketChanges changes() {
        return changes;
    }

    public boolean listened() {
        return listened;
    }
}
