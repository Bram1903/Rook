/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.position;

import ac.rook.core.simulation.setback.SetbackGround;
import ac.rook.core.simulation.setback.SetbackPosition;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import org.jspecify.annotations.Nullable;

public final class SafePosition {

    private static final double MAX_DROP = 4.0;
    private static final double MIN_JUMP_HEIGHT = 0.5;
    private static final double MAX_JUMP_DRIFT = 1.0;
    // where setbacks repeat, ground this far away is still the one to go back to
    private static final double MAX_HOP = 8.0;
    private static final int COLUMNS = 32;

    private final Location lowered = new Location();

    public @Nullable SetbackPosition onLastGround(
            AcceptedPosition accepted,
            Location now,
            @Nullable Location lastGround,
            boolean repeat,
            SetbackGround ground) {
        if (lastGround != null
                && (accepted.pending() || !isOnGround(accepted.at(), ground))
                && accepted.at().y() - lastGround.y() <= MAX_DROP
                && ground.stands(lastGround).isTrue()
                && (lastGround.onGround() && !repeat || isOnGround(lastGround, ground))
                && (jumped(now, lastGround) || (repeat || accepted.pending()) && hopped(lastGround, accepted.at()))) {
            return at(lastGround, accepted.at(), accepted.fallen());
        }
        return null;
    }

    public static boolean falls(Location at, double fallen, SetbackGround ground) {
        return fallen > MAX_DROP || fallen > 0.0 && Double.isNaN(ground.restingBelow(at, MAX_DROP));
    }

    public static boolean isOnGround(Location at, SetbackGround ground) {
        return ground.restingBelow(at, MAX_DROP) == at.y();
    }

    private static boolean jumped(Location now, Location lastGround) {
        return now.y() >= lastGround.y() + MIN_JUMP_HEIGHT && drift(now, lastGround) <= MAX_JUMP_DRIFT;
    }

    private static boolean hopped(Location lastGround, Location accepted) {
        return lastGround.y() <= accepted.y() && drift(accepted, lastGround) <= MAX_HOP;
    }

    public SetbackPosition below(Location from, double fallen, SetbackGround ground) {
        double floor = ground.restingBelow(from, MAX_DROP);
        double height = Double.isNaN(floor) ? from.y() - MAX_DROP : floor;
        lowered.set(from).position(from.x(), height, from.z());
        boolean blocked = ground.fits(lowered, Pose.SWIMMING).isFalse()
                && !ground.fits(from, Pose.SWIMMING).isFalse();
        return at(blocked ? from : lowered, from, fallen);
    }

    public Location fallNear(Location start, Location end, SetbackGround ground) {
        double top = Math.max(start.y(), end.y());
        for (int column = 0; column < COLUMNS; column++) {
            double fraction = (double) column / COLUMNS;
            double x = start.x() + (end.x() - start.x()) * fraction;
            double z = start.z() + (end.z() - start.z()) * fraction;
            if (open(x, top, z, end.y(), ground)) {
                return new Location().set(end).position(x, end.y(), z);
            }
        }
        return end;
    }

    private boolean open(double x, double top, double z, double bottom, SetbackGround ground) {
        double floor = ground.restingBelow(lowered.position(x, top, z), top - bottom);
        return (Double.isNaN(floor) || floor <= bottom)
                && ground.stands(lowered.position(x, bottom, z)).isTrue();
    }

    private static SetbackPosition at(Location position, Location from, double fallen) {
        double dropped = Math.max(0.0, from.y() - position.y());
        return SetbackPosition.of(position, dropped, fallen + dropped);
    }

    private static double drift(Location at, Location from) {
        return Math.hypot(at.x() - from.x(), at.z() - from.z());
    }
}
