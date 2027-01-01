/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.table;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.codec.PacketConstructor;
import ac.rook.protocol.packet.codec.PacketConstructors;
import ac.rook.protocol.packet.type.PacketType;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

public final class PacketCodecTable {
    private volatile Constructors constructors;
    // the connection's thread alone switches it and makes packets of it
    private int generation;

    public PacketCodecTable(ProtocolIds protocol, ProtocolPackets ids, PacketConstructors packets) {
        Constructors made = new Constructors(ids);
        for (PacketConstructor packet : packets.on(protocol, ids)) {
            made.put(packet);
        }

        this.constructors = made;
    }

    private PacketCodecTable(Constructors constructors) {
        this.constructors = constructors;
    }

    public PacketCodecTable copy() {
        return new PacketCodecTable(constructors);
    }

    public void switchTo(PacketCodecTable other) {
        constructors = other.constructors;
        generation++;
    }

    public int generation() {
        return generation;
    }

    public @Nullable PacketConstructor constructor(PacketType<?> type) {
        return constructors.of(type);
    }

    @SuppressWarnings("unchecked")
    public <P extends Packet> @Nullable P create(PacketType<P> type) {
        PacketConstructor constructor = constructor(type);
        if (constructor == null) {
            return null;
        }
        Packet packet = constructor.passing();
        return (P) packet;
    }

    private static final class Constructors {
        private final ProtocolPackets ids;
        private final @Nullable PacketConstructor[][] byTable = new PacketConstructor[PacketTables.COUNT][0];

        private Constructors(ProtocolPackets ids) {
            this.ids = ids;
        }

        private @Nullable PacketConstructor of(PacketType<?> type) {
            @Nullable PacketConstructor[] byId = byTable[PacketTables.index(type)];
            int id = ids.id(type);
            return id < 0 || id >= byId.length ? null : byId[id];
        }

        private void put(PacketConstructor constructor) {
            int table = PacketTables.index(constructor.type());
            int id = ids.id(constructor.type());
            if (byTable[table].length <= id) {
                byTable[table] = Arrays.copyOf(byTable[table], id + 1);
            }
            byTable[table][id] = constructor;
        }
    }
}
