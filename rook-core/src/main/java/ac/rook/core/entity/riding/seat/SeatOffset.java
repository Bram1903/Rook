/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.riding.seat;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

public final class SeatOffset {

    @Getter
    private final PossiblePosition points = new PossiblePosition();

    @Getter
    private final PossiblePosition attachments = new PossiblePosition();

    private @Nullable Object vehicle;
    private long sizesVersion = -1;
    private long passengersVersion = -1;
    private boolean animating;
    private long passengerVersion = -1;
    private boolean pointsSet;
    private boolean attachmentsSet;

    public boolean matches(
            Object vehicle, long sizesVersion, long passengersVersion, boolean animating, long passengerVersion) {
        return this.vehicle == vehicle
                && this.sizesVersion == sizesVersion
                && this.passengersVersion == passengersVersion
                && this.animating == animating
                && this.passengerVersion == passengerVersion;
    }

    public void start(
            Object vehicle, long sizesVersion, long passengersVersion, boolean animating, long passengerVersion) {
        this.vehicle = vehicle;
        this.sizesVersion = sizesVersion;
        this.passengersVersion = passengersVersion;
        this.animating = animating;
        this.passengerVersion = passengerVersion;
        pointsSet = false;
        attachmentsSet = false;
        points.set(0.0, 0.0, 0.0);
        attachments.set(0.0, 0.0, 0.0);
    }

    public void includePoint(@Nullable Vector3d point) {
        if (point != null) {
            include(points, pointsSet, point.x(), point.y(), point.z());
            pointsSet = true;
        }
    }

    public void includePoint(double x, double y, double z) {
        include(points, pointsSet, x, y, z);
        pointsSet = true;
    }

    public void includeAttachment(@Nullable Vector3d attachment) {
        if (attachment != null) {
            include(attachments, attachmentsSet, attachment.x(), attachment.y(), attachment.z());
            attachmentsSet = true;
        }
    }

    private static void include(PossiblePosition box, boolean filled, double x, double y, double z) {
        if (filled) {
            box.include(x, y, z);
        } else {
            box.set(x, y, z);
        }
    }
}
