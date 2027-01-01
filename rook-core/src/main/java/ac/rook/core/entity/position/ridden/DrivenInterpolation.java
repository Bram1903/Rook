/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position.ridden;

import ac.rook.core.entity.position.EntityPosition;
import ac.rook.core.entity.position.YawRange;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.UpdateTicks;
import ac.rook.core.player.replica.vehicle.mount.HeldRod;
import ac.rook.core.player.replica.vehicle.move.SentVehicleMove;
import ac.rook.core.player.replica.vehicle.move.VehicleMoves;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

public final class DrivenInterpolation {

    private static final long NEVER = Long.MIN_VALUE;
    private static final long UNTIL_RECEIVED = Long.MAX_VALUE;

    private final UpdateTicks ticks;
    private final int interpolationTicks;
    private final boolean pushedAfterSent;
    private final boolean fixedTarget;

    @Getter
    private final MountInterpolation mount;

    private final TeleportInterpolation teleport;
    private final RodInterpolation rod;
    private final YawRange yaws = new YawRange();
    private long startedAt = UNTIL_RECEIVED;
    private long putAt = NEVER;
    private @Nullable EntityUpdate followed;

    DrivenInterpolation(
            UpdateTicks ticks,
            EntityUpdates updates,
            int interpolationTicks,
            boolean pushedAfterSent,
            boolean fixedTarget) {
        this.ticks = ticks;
        this.interpolationTicks = interpolationTicks;
        this.pushedAfterSent = pushedAfterSent;
        this.fixedTarget = fixedTarget;
        this.mount = new MountInterpolation(updates, interpolationTicks);
        this.teleport = new TeleportInterpolation(ticks, interpolationTicks);
        this.rod = new RodInterpolation(interpolationTicks);
    }

    PossiblePosition collectPositions(
            VehicleMoves moves, PossiblePosition into, boolean include, boolean pushed, long tick) {
        SentVehicleMove previous = moves.previous();
        if (include) {
            into.include(previous.x(), previous.y(), previous.z());
        } else {
            into.set(previous.x(), previous.y(), previous.z());
        }
        SentVehicleMove current = moves.current();
        if (current.sent()) {
            into.include(current.x(), current.y(), current.z());
        }
        if (mount.isActive(tick)) {
            into.include(mount.from());
        }
        teleport.includeInto(into, tick);
        return pushed && pushedAfterSent ? into.inflate(EntityPosition.PISTON_PUSH) : into;
    }

    YawRange yaws(SentVehicleMove previous, SentVehicleMove current, boolean mayBeUncontrolled, long tick) {
        yaws.set(previous.yaw());
        if (mayBeUncontrolled || mount.mayInterpolate(tick - 1)) { // whose turns are sent a tick late
            yaws.unknown();
            return yaws;
        }
        if (current.sent()) {
            yaws.rotateTo(current.yaw());
        }
        teleport.rotate(yaws);
        return yaws;
    }

    void teleported(EntityUpdate update, VehicleMoves moves) {
        teleport.start(update, moves);
    }

    void followed(EntityUpdate update) {
        followed = update;
    }

    void mayArrive(HeldRod held, long tick) {
        rod.mayArrive(held, tick);
    }

    void arrived(HeldRod held, long tick) {
        rod.arrived(held, tick);
    }

    // ClientPacketListener.handleMoveVehicle ends the interpolation from the mount, or it is one to there
    void putByServer(double x, double y, double z, long tick) {
        mount.within().set(x, y, z);
        putAt = tick;
        mayStart();
    }

    void mayStart() {
        startedAt = UNTIL_RECEIVED;
    }

    void started(long tick) {
        startedAt = tick;
    }

    // LivingEntity.lerpTargetY: the last step has no target left to send
    public boolean hasEnded(long tick) {
        return fixedTarget && startedAt != UNTIL_RECEIVED && tick > startedAt + interpolationTicks - 2;
    }

    public boolean certainlyStands(long tick) {
        if (putAt != NEVER && tick < putAt + interpolationTicks - 1) {
            return false;
        }
        if (followed != null) {
            long latest = ticks.latest(followed);
            if (!ticks.known(latest) || tick < latest + interpolationTicks - 1) {
                return false;
            }
        }
        return rod.certainlyStands(tick);
    }

    // InterpolationHandler.interpolate takes the motion of the last tick along in what its rider sends
    boolean sendsLastMotion(long tick) {
        return !fixedTarget && rod.arrivedBefore(tick - 1);
    }

    public boolean teleportActive(long tick) {
        return teleport.isActive(tick);
    }
}
