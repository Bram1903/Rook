/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.pick.rotation;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.position.YawRange;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.vehicle.move.SentVehicleMove;
import ac.rook.core.player.replica.vehicle.move.VehicleMoves;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

// AbstractBoat.positionRider rotates its passenger behind the pick. From 26.3 on LocalPlayer.sendChanges sends the
// rotation behind that, before it LocalPlayer.tick sent it ahead
public final class BoatRotation {

    private static final float MAX_HEAD_ROTATION = 105.0F; // AbstractBoat.clampRotation
    private static final double ROUNDING = 1.0E-2; // more than the floats of a rotation lose in a tick

    private final RookPlayer player;
    private final boolean sentAfterVehicle;
    private final YawRange yaws = new YawRange();

    public BoatRotation(RookPlayer player) {
        this.player = player;
        this.sentAfterVehicle = player.user().protocol().isAtLeast(Release.V26_3);
    }

    // Minecart.positionRider rotates its passenger only on the experimental track, and by an option of the client
    public boolean unknown() {
        TrackedEntity ridden = ridden();
        if (ridden == null) {
            return false;
        }
        if (ridden.boat()) {
            boolean driven =
                    drives(ridden) && player.vehicle().moves().current().sent();
            return driven ? drivenUnknown(ridden) : mayBeClamped(ridden);
        }
        return ridden.mayFollowTrack();
    }

    private @Nullable TrackedEntity ridden() {
        boolean mayRide = sentAfterVehicle && player.vehicle().riding().canBeTrue();
        return mayRide ? player.vehicle().moved() : null;
    }

    private static boolean drives(TrackedEntity boat) {
        return boat.riding().mayBeDrivenByPlayer();
    }

    // AbstractBoat.setInput outlives the rider before, a move of the first ticks sends where the boat interpolates to,
    // and handleMoveVehicle sends one more
    private boolean drivenUnknown(TrackedEntity boat) {
        VehicleMoves moves = player.vehicle().moves();
        long tick = player.ticks().count();
        return !drivenBefore(boat)
                || moves.count().respondedThisTick()
                || boat.position().ridden().driven().mount().mayInterpolate(tick);
    }

    private boolean drivenBefore(TrackedEntity boat) {
        VehicleMoves moves = player.vehicle().moves();
        SentVehicleMove previous = moves.previous();
        return moves.rowing().rows(player.vehicle()) || previous.sent() && previous.vehicle() == boat.id();
    }

    private boolean mayBeClamped(TrackedEntity boat) {
        boat.position().previousRiderYaws(player.ticks().count(), yaws); // a boat that just stopped clamps once more
        float yaw = player.positions().current().yaw();
        boolean atEdge =
                yaws.distance(yaw - MAX_HEAD_ROTATION) < ROUNDING || yaws.distance(yaw + MAX_HEAD_ROTATION) < ROUNDING;
        return atEdge && yaws.from() != yaws.to();
    }

    // AbstractBoat.controlBoat rotates the boat by as much as its driver
    public float degrees() {
        TrackedEntity ridden = ridden();
        if (ridden == null || !ridden.boat() || !drives(ridden)) {
            return 0.0F;
        }
        VehicleMoves moves = player.vehicle().moves();
        return moves.current().sent() && drivenBefore(ridden)
                ? moves.current().yaw() - moves.previous().yaw()
                : 0.0F;
    }
}
