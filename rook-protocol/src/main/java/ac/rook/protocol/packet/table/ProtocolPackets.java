/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.table;

import ac.rook.protocol.data.ProtocolTables;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import org.jspecify.annotations.Nullable;

public final class ProtocolPackets {
    private final ProtocolPacketTable[] all = new ProtocolPacketTable[PacketTables.COUNT];

    public ProtocolPackets(PacketTables packets, ProtocolTables tables) {
        for (int index = 0; index < all.length; index++) {
            all[index] = new ProtocolPacketTable(packets.table(index), tables);
        }
    }

    public @Nullable PacketType<?> type(Phase phase, PacketFlow flow, int id) {
        return all[PacketTables.index(phase, flow)].type(id);
    }

    public int id(PacketType<?> type) {
        return all[PacketTables.index(type)].id(type);
    }
}
