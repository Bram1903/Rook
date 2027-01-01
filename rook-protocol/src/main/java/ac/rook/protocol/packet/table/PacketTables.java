/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.table;

import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.handshake.Handshake;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.status.Status;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;

import java.util.List;

public final class PacketTables {
    public static final int COUNT = Phase.values().length * PacketFlow.values().length;

    private final PacketTable[] all = new PacketTable[COUNT];

    public PacketTables() {
        put(Phase.HANDSHAKE, Handshake.Serverbound.types(), List.of());
        put(Phase.STATUS, Status.Serverbound.types(), Status.Clientbound.types());
        put(Phase.LOGIN, Login.Serverbound.types(), Login.Clientbound.types());
        put(Phase.CONFIGURATION, Configuration.Serverbound.types(), Configuration.Clientbound.types());
        put(Phase.PLAY, Play.Serverbound.types(), Play.Clientbound.types());
    }

    private void put(
            Phase phase, List<? extends PacketType<?>> serverbound, List<? extends PacketType<?>> clientbound) {
        all[index(phase, PacketFlow.SERVERBOUND)] = new PacketTable(phase, PacketFlow.SERVERBOUND, serverbound);
        all[index(phase, PacketFlow.CLIENTBOUND)] = new PacketTable(phase, PacketFlow.CLIENTBOUND, clientbound);
    }

    public static int index(Phase phase, PacketFlow flow) {
        return phase.ordinal() * 2 + flow.ordinal();
    }

    public static int index(PacketType<?> type) {
        return index(type.phase(), type.flow());
    }

    public PacketTable table(int index) {
        return all[index];
    }
}
