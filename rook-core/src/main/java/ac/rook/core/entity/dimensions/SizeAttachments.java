/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.dimensions;

import ac.rook.core.entity.riding.seat.PassengerPoints;
import ac.rook.core.entity.riding.seat.SeatOffset;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.Seat;
import lombok.Getter;

public final class SizeAttachments implements PassengerPoints {

    public static final int CAMEL_POSE_TICKS = 52; // Camel.isInPoseTransition
    private static final long STILL = Long.MAX_VALUE;
    private static final double STRIDER_WALK = 0.06; // Strider.getPassengerAttachmentPoint, 0.12 * 2 * 0.25

    private final TrackedDimensions dimensions;

    @Getter
    private final EntityType type;

    private final GameData data;

    SizeAttachments(TrackedDimensions dimensions, EntityType type, GameData data) {
        this.dimensions = dimensions;
        this.type = type;
        this.data = data;
    }

    @Override
    public long version() {
        return dimensions.version();
    }

    @Override
    public void includeVehicleAttachments(float vehicleWidth, SeatOffset into) {
        for (int index = 0; index < dimensions.sizeCount(); index++) {
            DimensionsContext context = dimensions.context(index);
            into.includeAttachment(data.vehicleAttachment(type, context.pose(), context, vehicleWidth));
        }
    }

    public void includePassengerPoints(Seat seat, boolean animating, SeatOffset into) {
        for (int index = 0; index < dimensions.sizeCount(); index++) {
            DimensionsContext context = dimensions.context(index);
            include(context, seat, context, into);
            if (animating) {
                includeAnimations(context, seat, into);
            }
            if (context.pose().equals(Pose.SITTING)) {
                includeAnimations(context.withPose(Pose.STANDING), seat, into);
            }
        }
    }

    private void include(DimensionsContext context, Seat seat, DimensionsContext animated, SeatOffset into) {
        // Interaction.onSyncedDataUpdated, Entity.dimensions stay those of its type until the server sends a size
        if (type.equals(EntityType.INTERACTION) && !context.interactionSized()) {
            into.includePoint(0.0, 0.0, 0.0);
            return;
        }
        Vector3d point = data.passengerAttachment(type, context.pose(), animated, seat);
        if (point == null || !type.equals(EntityType.STRIDER)) {
            into.includePoint(point);
            return;
        }
        double walk = STRIDER_WALK * Math.abs(context.scale());
        into.includePoint(point.x(), point.y() - walk, point.z());
        into.includePoint(point.x(), point.y() + walk, point.z());
    }

    private void includeAnimations(DimensionsContext context, Seat seat, SeatOffset into) {
        for (int standing = 0; standing <= 1; standing++) {
            include(context, seat, context.withAnimation(standing, STILL), into);
            for (long time = 0; time <= CAMEL_POSE_TICKS; time++) {
                include(context, seat, context.withAnimation(standing, time), into);
            }
        }
    }
}
