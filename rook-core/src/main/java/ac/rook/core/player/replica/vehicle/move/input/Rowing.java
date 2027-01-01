/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.move.input;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.replica.vehicle.Vehicle;
import org.jspecify.annotations.Nullable;

// how long the player certainly sits in front in one boat, whose oars LocalPlayer.rideTick gives its keys
public final class Rowing {

    private @Nullable TrackedEntity boat;
    private int ticks;
    private int pendingMounts;
    private boolean mounted;

    public void tickEnd(Vehicle vehicle, boolean ridden) {
        TrackedEntity entity = vehicle.certain() ? vehicle.possible(0) : null;
        boolean inFront = entity != null && entity.boat() && !entity.riding().mayBeUncontrolled();
        ticks = inFront && ridden && entity == boat ? ticks + 1 : 0;
        boat = inFront ? entity : null;
        mounted = false;
    }

    public void mountSent() {
        pendingMounts++;
    }

    public void mountReceived() {
        pendingMounts--;
        mounted = true;
    }

    // LocalPlayer.isHandsBusy, which LocalPlayer.removeVehicle resets. Each passengers packet first ejects the player
    public boolean handsBusy(Vehicle vehicle) {
        return pendingMounts == 0 && !mounted && rows(vehicle);
    }

    public boolean rows(Vehicle vehicle) {
        return ticks > 0 && vehicle.certain() && vehicle.possible(0) == boat;
    }
}
