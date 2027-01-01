/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.pick.rotation;

import ac.rook.core.player.RookPlayer;

public final class UncertainPick {

    private final RookPlayer player;
    private final RiderHeadYaw riderHeadYaw;
    private final BoatRotation boatRotation;

    public UncertainPick(RookPlayer player) {
        this.player = player;
        this.riderHeadYaw = new RiderHeadYaw(player);
        this.boatRotation = new BoatRotation(player);
    }

    public boolean rotatedByVehicle() {
        return boatRotation.unknown();
    }

    public boolean rotatedByServer() {
        return riderHeadYaw.mayBeRotated();
    }

    public boolean otherCamera() {
        return player.trackers().simulation().mayBeOtherCamera();
    }
}
