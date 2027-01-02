/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle;

import ac.rook.core.math.Degrees;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.vehicle.RemountInterpolation;
import ac.rook.core.simulation.tick.vehicle.TickVehicle;
import ac.rook.core.simulation.vehicle.boat.BoatDeltaRotation;
import ac.rook.core.simulation.vehicle.ridden.RiddenMount;
import lombok.Getter;

@Getter
public final class DeltaRotation {

    public static final float NAUTILUS = 0.5F; // AbstractNautilus.tickRidden
    public static final float RIDER_PITCH = 0.5F; // getRiddenRotation of AbstractHorse, HappyGhast and AbstractNautilus
    private static final float HAPPY_GHAST = 0.08F; // HappyGhast.tickRidden
    private static final double ROUNDING = 1.0E-3; // more than the floats of a rotation lose in a tick

    private final BoatDeltaRotation boat = new BoatDeltaRotation();
    private final Span possible = new Span().clear();
    private double rotated;
    private double yawOffset;
    private double pitchOffset;

    public void tick(Tick tick) {
        possible.clear();
        yawOffset = 0.0;
        pitchOffset = 0.0;
        if (!steered(tick)) {
            boat.clear();
            return;
        }
        float previousYaw = tick.previous().yaw();
        float yaw = tick.current().yaw();
        double rounding = ROUNDING + 2.0 * Degrees.rounding(Math.max(Math.abs(previousYaw), Math.abs(yaw)));
        if (tick.mover() == Mover.BOAT) {
            rotated = (double) yaw - previousYaw;
            boat.collect(tick, possible);
            boat.update(rotated, rounding);
        } else {
            boat.clear();
            rotated = Degrees.wrap(yaw - previousYaw);
            followRider(tick, previousYaw);
        }
        if (!possible.isEmpty()) {
            yawOffset = Math.max(0.0, distance(tick.mover()) - rounding);
        }
    }

    private static boolean steered(Tick tick) {
        TickVehicle vehicle = tick.vehicle();
        return tick.mover().vehicle()
                && vehicle.ticked().isTrue()
                && !vehicle.mounting()
                && !vehicle.teleporting()
                && vehicle.interpolation().remount() == RemountInterpolation.NONE
                && !tick.teleports().teleported();
    }

    private void followRider(Tick tick, float previousYaw) {
        RiddenMount ridden = tick.vehicle().ridden();
        float toRider = Degrees.wrap(ridden.riderYaw() - previousYaw);
        float riddenPitch = ridden.riderPitch() * RIDER_PITCH;
        possible.set(toRider * rotationShare(tick.mover()));
        pitchOffset = Math.max(0.0, Math.abs(tick.current().pitch() - riddenPitch) - ROUNDING);
        // Camel.getRiddenRotation, and LivingEntity.aiStep leaves out travelRidden for a dead mount
        boolean mayStay = tick.mover() == Mover.CAMEL && ridden.ignoresInput().canBeTrue()
                || tick.vehicle().dying().canBeTrue();
        if (mayStay) {
            possible.include(0.0);
            pitchOffset = Math.min(
                    pitchOffset,
                    Math.abs(tick.current().pitch() - tick.previous().pitch()));
        }
    }

    public static boolean followsRiderYaw(Mover mover) {
        return mover.ridden() && rotationShare(mover) == 1.0F;
    }

    private static float rotationShare(Mover mover) {
        return switch (mover) {
            case HAPPY_GHAST -> HAPPY_GHAST;
            case NAUTILUS -> NAUTILUS;
            default -> 1.0F; // tickRidden of AbstractHorse, Pig and Strider
        };
    }

    // a boat's yaw is never wrapped
    private double distance(Mover mover) {
        double distance = possible.distanceTo(rotated);
        boolean shorterAround = mover != Mover.BOAT && distance > Degrees.HALF_CIRCLE;
        return shorterAround ? Degrees.FULL_CIRCLE - distance : distance;
    }

    public boolean impossible() {
        return yawOffset > 0.0 || pitchOffset > 0.0;
    }
}
