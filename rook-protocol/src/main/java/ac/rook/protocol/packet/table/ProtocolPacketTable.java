/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.table;

import ac.rook.protocol.data.ProtocolTable;
import ac.rook.protocol.data.ProtocolTables;
import ac.rook.protocol.packet.type.PacketType;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

final class ProtocolPacketTable {
    private final PacketTable table;
    private final @Nullable PacketType<?>[] typeById;
    private final int[] idByNumber;

    ProtocolPacketTable(PacketTable table, ProtocolTables tables) {
        ProtocolTable stored = tables.hasTable(table.name()) ? tables.table(table.name()) : null;

        this.table = table;
        this.typeById = new PacketType<?>[stored == null ? 0 : stored.size()];
        this.idByNumber = new int[table.size()];

        Arrays.fill(idByNumber, -1);
        if (stored != null) {
            fill(stored);
        }
    }

    private void fill(ProtocolTable protocolTable) {
        for (int id = 0; id < protocolTable.size(); id++) {
            String storedName = protocolTable.name(id);
            if (storedName == null) {
                continue;
            }
            PacketType<?> type = table.named(storedName);
            if (type == null) {
                typeById[id] = table.nameOnly(storedName);
                continue;
            }
            typeById[id] = type;
            idByNumber[table.number(type)] = id;
        }
    }

    @Nullable
    PacketType<?> type(int id) {
        return id >= 0 && id < typeById.length ? typeById[id] : null;
    }

    int id(PacketType<?> type) {
        int number = table.number(type);
        return number < 0 ? -1 : idByNumber[number];
    }
}
