/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.path;

import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.connection.hold.ConnectionHolds;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.packet.Outcome;
import ac.rook.protocol.connection.position.ReadPosition;
import ac.rook.protocol.event.packet.Hold;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

final class ListenStageContext implements ListenContext {
    private final ConnectionUser user;
    private final ConnectionHolds holds;
    private final CurrentPacket packet;
    private @Nullable ReadPosition open;

    ListenStageContext(ConnectionUser user, ConnectionHolds holds, CurrentPacket packet) {
        this.user = user;
        this.holds = holds;
        this.packet = packet;
    }

    void open(ReadPosition at) {
        open = at;
    }

    void close() {
        open = null;
    }

    @Override
    public ProtocolUser user() {
        return user;
    }

    @Override
    public Origin origin() {
        return packet.origin();
    }

    @Override
    public long serial() {
        return packet.serial();
    }

    @Override
    public long nanos() {
        return packet.nanos();
    }

    @Override
    public void cancel() {
        if (open == null) {
            throw new IllegalStateException("Cancelled a packet after its listener returned");
        }
        packet.outcome(Outcome.CANCELLED);
    }

    @Override
    public Hold hold() {
        ReadPosition at = open;
        if (at == null) {
            throw new IllegalStateException("Cannot hold a packet after its listener returned");
        }
        if (at.phases().phase(packet.flow()) != Phase.PLAY) {
            throw new IllegalStateException("Cannot hold " + packet.type() + " outside the play phase");
        }
        return holds.hold(at, packet.flow());
    }

    @Override
    public void sendAhead(ClientboundPacket packet) {
        user.sendAhead(packet, sendPosition(), origin());
    }

    @Override
    public void sendBehind(ClientboundPacket packet) {
        user.sendBehind(packet, sendPosition(), origin());
    }

    private Position sendPosition() {
        ReadPosition at = open;
        if (at == null || packet.flow() != PacketFlow.CLIENTBOUND) {
            throw new IllegalStateException("Cannot send beside " + packet.type());
        }
        return at.position();
    }
}
