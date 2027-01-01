/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.response;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.exemption.Exempt;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.movement.teleport.Teleports;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.packet.common.serverbound.Pong;
import ac.rook.protocol.packet.play.serverbound.move.AcceptTeleportation;

// ClientPacketListener handles pings and teleports on one thread, in the order they arrive. The connection keeps that
// order at any latency, so a client that breaks it does so on purpose
public final class ResponseOrder {

    private static final Text PACKET_ERROR = Text.translatable("disconnect.packetError");

    private final RookPlayer player;
    private final ConfigHolder config;
    private long lateAccepts;
    private boolean disconnected;

    public ResponseOrder(RookPlayer player, ConfigHolder config) {
        this.player = player;
        this.config = config;
    }

    public void pong(Pong pong, long nanos) {
        Transactions transactions = player.transactions();
        if (transactions.pongOutOfOrder()) {
            broken("pong " + pong.id() + " received before an older one", nanos);
        } else if (transactions.pongNotPending()) {
            broken("pong " + pong.id() + " without a ping", nanos);
        } else if (player.teleports().lateAccepts() > lateAccepts) {
            broken("pong " + pong.id() + " received before a teleport was accepted", nanos);
        }
        lateAccepts = player.teleports().lateAccepts();
    }

    public void accepted(AcceptTeleportation accept, long nanos) {
        Teleports teleports = player.teleports();
        if (!teleports.known()) {
            broken("teleport " + accept.id() + " that was not sent", nanos);
        } else if (teleports.leftOut() > 0) {
            broken("teleport " + accept.id() + " received before an older one", nanos);
        } else if (teleports.pingBefore() > player.transactions().lastTransactionReceived()) {
            broken("teleport " + accept.id() + " accepted before an older pong", nanos);
        }
    }

    private void broken(String detail, long nanos) {
        if (disconnected
                || player.limits().exempt(Limit.OUT_OF_ORDER, nanos)
                || player.exemptions().coversEveryCheck(Exempt.CHECK, nanos)
                || player.exemptions().coversEveryCheck(Exempt.PUNISHMENT, nanos)) {
            return;
        }
        ReachedLimit reached = new ReachedLimit(Limit.OUT_OF_ORDER, 1, 0, detail);
        if (!player.recording().mitigates() || !player.recording().punishes()) {
            player.limits().record(reached, nanos);
        } else if (config.current().connection().disconnectOutOfOrder()) {
            disconnected = player.limits().disconnect(reached, PACKET_ERROR, detail, nanos);
        } else {
            player.limits().setBack(reached, detail, nanos);
        }
    }
}
