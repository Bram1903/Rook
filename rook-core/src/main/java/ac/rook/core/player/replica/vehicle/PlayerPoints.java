/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle;

import ac.rook.core.entity.riding.seat.PassengerPoints;
import ac.rook.core.entity.riding.seat.SeatOffset;
import ac.rook.core.player.replica.status.attributes.AppliedScale;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsContext;

import java.util.List;

final class PlayerPoints implements PassengerPoints {

    private record ScaledPlayer(double scale) implements EntityDimensionsContext {}

    private final AppliedScale scale;
    private final ProtocolUser user;
    private final List<Pose> poses;

    PlayerPoints(AppliedScale scale, ProtocolUser user, List<Pose> poses) {
        this.scale = scale;
        this.user = user;
        this.poses = poses;
    }

    @Override
    public EntityType type() {
        return EntityType.PLAYER;
    }

    @Override
    public long version() {
        long version = scale.possibleCount();
        for (int index = 0; index < scale.possibleCount(); index++) {
            version = version * 31 + Double.doubleToLongBits(scale.possible(index));
        }
        return version;
    }

    @Override
    public void includeVehicleAttachments(float vehicleWidth, SeatOffset into) {
        for (int index = 0; index < scale.possibleCount(); index++) {
            ScaledPlayer player = new ScaledPlayer(scale.possible(index));
            for (Pose pose : poses) {
                into.includeAttachment(user.data().vehicleAttachment(EntityType.PLAYER, pose, player, vehicleWidth));
            }
        }
    }
}
