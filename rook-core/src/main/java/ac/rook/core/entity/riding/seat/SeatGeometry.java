/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.riding.seat;

import ac.rook.core.entity.position.YawRange;
import ac.rook.core.entity.update.PossiblePosition;

public final class SeatGeometry {

    private static final double SINE_STEP = 2.0 * Math.PI / 65536.0; // Mth.SIN
    private static final double SINE_ROUNDING = 1.0E-7;
    private static final double RADIANS = Math.PI / 180.0;

    private double minX;
    private double maxX;
    private double minZ;
    private double maxZ;
    private double minOffset;
    private double maxOffset;

    public PossiblePosition place(PossiblePosition position, SeatOffset offset, YawRange yaws, PossiblePosition into) {
        rotate(offset.points(), yaws);
        PossiblePosition points = offset.points();
        PossiblePosition attachments = offset.attachments();
        return into.set(
                position.minX() + minX - attachments.maxX(),
                position.minY() + points.minY() - attachments.maxY(),
                position.minZ() + minZ - attachments.maxZ(),
                position.maxX() + maxX - attachments.minX(),
                position.maxY() + points.maxY() - attachments.minY(),
                position.maxZ() + maxZ - attachments.minZ());
    }

    private void rotate(PossiblePosition points, YawRange yaws) {
        minX = Double.POSITIVE_INFINITY;
        maxX = Double.NEGATIVE_INFINITY;
        minZ = Double.POSITIVE_INFINITY;
        maxZ = Double.NEGATIVE_INFINITY;
        double from = -yaws.to() * RADIANS - SINE_STEP;
        double to = -yaws.from() * RADIANS + SINE_STEP;
        corner(points.minX(), points.minZ(), from, to, yaws.full());
        if (points.maxX() == points.minX() && points.maxZ() == points.minZ()) {
            return;
        }
        corner(points.minX(), points.maxZ(), from, to, yaws.full());
        corner(points.maxX(), points.minZ(), from, to, yaws.full());
        corner(points.maxX(), points.maxZ(), from, to, yaws.full());
    }

    private void corner(double x, double z, double from, double to, boolean full) {
        double radius = Math.sqrt(x * x + z * z);
        double rounding = SINE_ROUNDING * (Math.abs(x) + Math.abs(z));
        boolean everyYaw = full || radius == 0.0;
        cosines(radius, everyYaw ? 0.0 : Math.atan2(z, x), from, to, everyYaw);
        minX = Math.min(minX, minOffset - rounding);
        maxX = Math.max(maxX, maxOffset + rounding);
        cosines(radius, everyYaw ? 0.0 : Math.atan2(-x, z), from, to, everyYaw);
        minZ = Math.min(minZ, minOffset - rounding);
        maxZ = Math.max(maxZ, maxOffset + rounding);
    }

    private void cosines(double radius, double phase, double from, double to, boolean everyYaw) {
        if (everyYaw) {
            minOffset = -radius;
            maxOffset = radius;
            return;
        }
        double first = Math.cos(from - phase);
        double last = Math.cos(to - phase);
        minOffset = passes(phase + Math.PI, from, to) ? -radius : radius * Math.min(first, last);
        maxOffset = passes(phase, from, to) ? radius : radius * Math.max(first, last);
    }

    private static boolean passes(double peak, double from, double to) {
        double circles = Math.ceil((from - peak) / (2.0 * Math.PI));
        return peak + circles * 2.0 * Math.PI <= to;
    }
}
