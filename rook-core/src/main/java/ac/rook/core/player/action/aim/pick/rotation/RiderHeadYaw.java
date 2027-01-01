/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.pick.rotation;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

// LocalPlayer.getViewYRot before 26.3 is LivingEntity.yHeadRot for a passenger, the yaw of the tick before. That is
// MC-259512, which a client may have fixed, so it picks along either of the two. Only AbstractBoat.onPassengerTurned
// rotates the head with the mouse
public final class RiderHeadYaw {

    private final RookPlayer player;
    private final boolean passengerLooksAlongHead;

    public RiderHeadYaw(RookPlayer player) {
        this.player = player;
        this.passengerLooksAlongHead = player.user().protocol().isBefore(Release.V26_3);
    }

    public boolean mayBePickedAlong() {
        return passengerLooksAlongHead && player.vehicle().any(RiderHeadYaw::keepsHead);
    }

    private static boolean keepsHead(@Nullable TrackedEntity ridden) {
        return ridden != null && !ridden.boat();
    }

    // LocalPlayer.lookAt rotates the head at once
    boolean mayBeRotated() {
        return mayBePickedAlong() && player.rotations().serverMayHaveRotated();
    }
}
