/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.attachment;

import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.EntityDimensions;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsContext;
import ac.rook.protocol.world.entity.dimensions.ProtocolEntityDimensions;
import ac.rook.protocol.world.entity.dimensions.Seat;
import ac.rook.protocol.world.entity.dimensions.TypeDimensions;
import ac.rook.protocol.world.entity.dimensions.attachment.passenger.PassengerRules;
import org.jspecify.annotations.Nullable;

public final class ProtocolAttachments {
    private final ProtocolEntityDimensions dimensions;
    private final PassengerRules passengers;
    private final SpiderVehicle spider = new SpiderVehicle();

    public ProtocolAttachments(ProtocolEntityDimensions dimensions, Protocol protocol) {
        this.dimensions = dimensions;
        this.passengers = new PassengerRules(protocol);
    }

    public @Nullable Vector3d passenger(EntityType entityType, Pose pose, EntityDimensionsContext context, Seat seat) {
        EntityDimensions sized = dimensions.dimensions(entityType, pose, context);
        PooledAttachments attachments = sized == null ? null : sized.attachments();
        if (sized == null || attachments == null) {
            return null;
        }
        TypeDimensions passenger = dimensions.type(seat.passenger());
        float scale = dimensions.scale(entityType, context) * passengers.ageScale(entityType, context.baby());
        Seating seating =
                new Seating(sized, attachments, pose, context, scale, seat, passenger != null && passenger.animal());
        return passengers.ruleOf(entityType).point(seating);
    }

    public @Nullable Vector3d vehicle(
            EntityType entityType, Pose pose, EntityDimensionsContext context, float vehicleWidth) {
        EntityDimensions sized = dimensions.dimensions(entityType, pose, context);
        PooledAttachments attachments = sized == null ? null : sized.attachments();
        if (sized == null || attachments == null) {
            return null;
        }
        if (entityType.equals(EntityType.SPIDER) || entityType.equals(EntityType.CAVE_SPIDER)) {
            Vector3d lower = spider.point(
                    entityType.equals(EntityType.CAVE_SPIDER),
                    sized.width(),
                    dimensions.scale(entityType, context),
                    vehicleWidth);
            if (lower != null) {
                return lower;
            }
        }
        return attachments.vehicle();
    }
}
