/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.move;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.protocol.geometry.vector.Vector3d;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

// ClientPacketListener.handleMoveVehicle and handleTeleportEntity send at once where the vehicle is. A move of the
// client's own tick comes right behind the player's rotation, LocalPlayer.tick and from 26.3 sendChanges
public final class VehicleResponses {

    private static final double MAX_DISTANCE = 1.0E-5F; // ClientPacketListener.handleMoveVehicle

    private final Transactions transactions;
    private final List<Vector3d> moves = new ArrayList<>();
    private int teleports;

    @Getter(AccessLevel.PACKAGE)
    private boolean rotated;

    private boolean wrongPosition;

    public VehicleResponses(Transactions transactions) {
        this.transactions = transactions;
    }

    // whether the last move was a reply, and not to where the server put the vehicle
    public boolean wrongPosition() {
        return wrongPosition;
    }

    public void serverMoved(Vector3d position) {
        moves.add(position);
        transactions.queueToPostPing(moves::removeFirst);
    }

    public void serverTeleported() {
        teleports++;
        transactions.queueToPostPing(() -> teleports--);
    }

    public void playerRotated() {
        rotated = true;
    }

    void moved(double x, double y, double z) {
        wrongPosition = !rotated && teleports == 0 && !movedTo(x, y, z);
        rotated = false;
    }

    void tickEnd() {
        rotated = false;
    }

    private boolean movedTo(double x, double y, double z) {
        for (int index = 0; index < moves.size(); index++) {
            Vector3d move = moves.get(index);
            double dx = x - move.x();
            double dy = y - move.y();
            double dz = z - move.z();
            if (dx * dx + dy * dy + dz * dz <= MAX_DISTANCE * MAX_DISTANCE) {
                return true;
            }
        }
        return false;
    }
}
