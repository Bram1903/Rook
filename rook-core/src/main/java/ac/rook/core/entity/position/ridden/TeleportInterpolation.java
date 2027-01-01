/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position.ridden;

import ac.rook.core.entity.position.YawRange;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.UpdateTicks;
import ac.rook.core.player.replica.vehicle.move.SentVehicleMove;
import ac.rook.core.player.replica.vehicle.move.VehicleMoves;
import org.jspecify.annotations.Nullable;

// the interpolation of a driven vehicle to where the server teleported it
final class TeleportInterpolation {

    private final UpdateTicks ticks;
    private final int interpolationTicks;
    private final PossiblePosition from = new PossiblePosition();
    private float fromYaw;
    private @Nullable EntityUpdate teleport;

    TeleportInterpolation(UpdateTicks ticks, int interpolationTicks) {
        this.ticks = ticks;
        this.interpolationTicks = interpolationTicks;
    }

    void start(EntityUpdate teleport, VehicleMoves moves) {
        SentVehicleMove previous = moves.previous();
        if (this.teleport == null) {
            from.set(previous.x(), previous.y(), previous.z());
            fromYaw = previous.yaw();
        } else {
            from.include(previous.x(), previous.y(), previous.z());
        }
        SentVehicleMove current = moves.current();
        if (current.sent()) {
            from.include(current.x(), current.y(), current.z());
        }
        this.teleport = teleport;
    }

    void includeInto(PossiblePosition into, long tick) {
        if (teleport == null) {
            return;
        }
        if (hasEnded(teleport, tick)) {
            teleport = null;
            return;
        }
        into.include(from);
    }

    void rotate(YawRange yaws) {
        if (teleport != null) {
            yaws.rotateTo(fromYaw);
        }
    }

    boolean isActive(long tick) {
        return teleport != null && !hasEnded(teleport, tick);
    }

    private boolean hasEnded(EntityUpdate teleport, long tick) {
        long latest = ticks.latest(teleport);
        return ticks.known(latest) && tick > latest + interpolationTicks;
    }
}
