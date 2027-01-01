/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.update;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.connection.update.PendingUpdates;

public final class VehicleUpdates extends PendingUpdates<VehicleUpdate> {

    public VehicleUpdates(Transactions transactions) {
        super(transactions);
    }

    // ClientPacketListener.handleMoveVehicle ignores a move of a vehicle its rider does not steer, and sends no reply
    public void uncontrolled() {
        for (int index = 0; index < count(); index++) {
            VehicleUpdate update = get(index);
            if (update.applied().canBeTrue()) {
                update.mayBeIgnored(true);
            }
        }
    }

    // ClientPacketListener.handleMoveVehicle sends at once where the vehicle is, so all up to it is applied
    public boolean confirmMove(double x, double y, double z) {
        for (int index = 0; index < count(); index++) {
            VehicleUpdate update = get(index);
            if (update.applied().isUnknown() && update.movesTo(x, y, z)) {
                appliedThrough(index);
                update.responded(true);
                return true;
            }
        }
        return false;
    }
}
