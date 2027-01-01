/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.position;

import ac.rook.protocol.connection.Transport;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.packet.SentPacket;
import ac.rook.protocol.connection.state.ConnectionProtocols;
import ac.rook.protocol.event.Listeners;
import ac.rook.protocol.event.table.PacketRow;
import ac.rook.protocol.event.table.PacketRows;
import ac.rook.protocol.event.table.PositionGroup;
import ac.rook.protocol.packet.table.PacketTables;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

public final class ConnectionPositions {
    private final Transport transport;
    private final Listeners listeners;
    private final ConnectionProtocols protocols;
    private final ReadPosition whole;
    private final ReadPosition behindClient;
    private @Nullable ReadPosition server;
    private @Nullable ReadPosition client;

    public ConnectionPositions(
            UserPhases phases, Transport transport, Listeners listeners, ConnectionProtocols protocols) {
        boolean server = !transport.distinct(Position.SERVER);

        this.transport = transport;
        this.listeners = listeners;
        this.protocols = protocols;
        this.whole = new ReadPosition(PositionGroup.atDefault(true, server), phases);
        this.behindClient = new ReadPosition(PositionGroup.atDefault(false, server), phases);
    }

    public void start(Position position) {
        PhaseState reached = whole.phases();
        PositionPhases phases =
                new PositionPhases(reached.phase(PacketFlow.SERVERBOUND), reached.phase(PacketFlow.CLIENTBOUND));
        switch (position) {
            case SERVER -> server = new ReadPosition(PositionGroup.SERVER, phases);
            case CLIENT -> client = new ReadPosition(PositionGroup.CLIENT, phases);
            case DEFAULT -> {}
        }
    }

    public @Nullable ReadPosition at(Position position) {
        return switch (position) {
            case DEFAULT -> client == null ? whole : behindClient;
            case SERVER -> server;
            case CLIENT -> client;
        };
    }

    // whether no position ahead of this one reads what the client sends
    public boolean first(ReadPosition at) {
        return at.position() != Position.SERVER || (client != null && !protocols.translated());
    }

    public Position entry(Position position) {
        return transport.distinct(position) ? position : Position.DEFAULT;
    }

    public @Nullable ReadPosition entered(Position entry, PacketFlow flow) {
        if (entry != Position.DEFAULT) {
            return at(entry);
        }
        return flow == PacketFlow.CLIENTBOUND && !transport.distinct(Position.CLIENT) ? whole : behindClient;
    }

    public Phase phase(Position entry, PacketFlow flow) {
        ReadPosition at = at(entry);
        return (at != null ? at : whole).phases().phase(flow);
    }

    public @Nullable PacketRows rows(ReadPosition at) {
        if (at.position() == Position.CLIENT && !protocols.translated()) {
            return null;
        }
        return listeners.tables().rows(at.group(), protocols.at(at.position()).index());
    }

    // a send is of the phase it was written in, whatever phase the position is in
    public @Nullable PacketRow identify(ReadPosition at, PacketRows rows, CurrentPacket packet) {
        SentPacket sent = packet.sent();
        int table = sent != null ? PacketTables.index(sent.type()) : at.phases().table(packet.flow());
        PacketRow row = rows.row(table, packet.id());
        packet.type(row != null ? row.type() : type(at, packet), table);
        return row;
    }

    private @Nullable PacketType<?> type(ReadPosition at, CurrentPacket packet) {
        SentPacket sent = packet.sent();
        if (sent != null) {
            return sent.type();
        }
        PacketFlow flow = packet.flow();
        return protocols.at(at.position()).codecs().packets().type(at.phases().phase(flow), flow, packet.id());
    }
}
