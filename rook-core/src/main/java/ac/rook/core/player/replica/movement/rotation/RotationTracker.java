/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.rotation;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerRotation;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;

public final class RotationTracker {

    private final SentRotations rotations;
    private final Positions positions;
    private final Vehicle vehicle;
    private final Transactions transactions;
    private final PendingRotations pending;

    public RotationTracker(
            SentRotations rotations,
            PendingRotations pending,
            Positions positions,
            Vehicle vehicle,
            Transactions transactions) {
        this.rotations = rotations;
        this.positions = positions;
        this.vehicle = vehicle;
        this.transactions = transactions;
        this.pending = pending;
    }

    public void useItem(UseItem packet) {
        rotations.used(packet.rotation());
    }

    public void movedByRotation(Rotation rotation) {
        pending.moved(rotation);
        moved(rotation);
    }

    public void moved(Rotation rotation) {
        rotations.sent(rotation, bySendPosition());
    }

    public void repeatUnsent() {
        rotations.repeatUnsent();
    }

    public void accepted() {
        rotations.accepted();
    }

    public void newPlayer(AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        transactions.queueToPrePing(rotations::newPlayerSent);
        pending.newPlayer();
        transactions.queueToPostPing(rotations::newPlayerReceived);
    }

    public void respawn(boolean keepsLastSent, AfterContext context) {
        if (!keepsLastSent) {
            newPlayer(context);
            return;
        }
        if (context.cancelled()) {
            return;
        }
        transactions.queueToPrePing(rotations::respawnSent);
        pending.newPlayer();
        transactions.queueToPostPing(rotations::respawnReceived);
    }

    public void playerRotation(PlayerRotation packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        serverRotated(context);
        ServerRotation rotation = ServerRotation.of(packet);
        pending.sent(rotation);
        transactions.queueToPostPing(() -> pending.due(rotation));
    }

    public void serverRotated(AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        rotations.serverRotationSent();
        transactions.queueToPostPing(rotations::serverRotationReceived);
    }

    public void tickEnd() {
        rotations.tickEnd();
    }

    // LocalPlayer.tick sends the rotation of a passenger without LocalPlayer.sendPosition
    private TriState bySendPosition() {
        TriState fromTick = positions.moveFromTick();
        if (fromTick.isFalse() || vehicle.riding().isTrue()) {
            return TriState.FALSE;
        }
        boolean certain = fromTick.isTrue() && vehicle.riding().isFalse() && !rotations.newPlayerPending();
        return certain ? TriState.TRUE : TriState.UNKNOWN;
    }
}
