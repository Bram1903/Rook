/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.recording.snapshot;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.table.PacketTables;
import ac.rook.protocol.packet.type.PacketType;

public record SnapshotPacket(PacketType<?> type, Origin origin, long nanos, Buffer bytes) {
    public CurrentPacket current() {
        CurrentPacket packet = new CurrentPacket(bytes).point(type.flow(), bytes, nanos);
        packet.number(0, origin, null);
        packet.type(type, PacketTables.index(type));
        return packet;
    }
}
