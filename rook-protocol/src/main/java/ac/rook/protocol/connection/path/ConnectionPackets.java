/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.path;

import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.table.PacketCodecTable;
import ac.rook.protocol.packet.table.PacketTables;
import ac.rook.protocol.user.ProtocolUser;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Objects;

public final class ConnectionPackets {
    private static final @Nullable Packet[] NO_PACKETS = new Packet[0];

    private final PacketCodecTable codecs;
    private final ProtocolUser user;
    private final @Nullable Packet[][] packets = new Packet[PacketTables.COUNT][];
    private int generation;

    public ConnectionPackets(PacketCodecTable codecs, ProtocolUser user) {
        this.codecs = codecs;
        this.user = user;

        Arrays.fill(packets, NO_PACKETS);
    }

    public Packet of(CurrentPacket packet) {
        int now = codecs.generation();
        if (now != generation) {
            generation = now;
            Arrays.fill(packets, NO_PACKETS);
        }
        @Nullable Packet[] byId = packets[packet.table()];
        Packet found = packet.id() < byId.length ? byId[packet.id()] : null;
        return found != null ? found : create(packet);
    }

    private Packet create(CurrentPacket packet) {
        int table = packet.table();
        int id = packet.id();
        Packet created = Objects.requireNonNull(codecs.create(Objects.requireNonNull(packet.type())));
        if (created instanceof SetEntityData entityData) {
            entityData.user(user);
        }
        if (id >= packets[table].length) {
            packets[table] = Arrays.copyOf(packets[table], id + 1);
        }
        packets[table][id] = created;
        return created;
    }
}
