/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions;

import ac.rook.protocol.world.entity.data.field.entity.Pose;
import org.jspecify.annotations.Nullable;

import java.util.Map;

public record TypeDimensions(
        boolean living,
        boolean animal,
        int updateInterval,
        Map<Pose, EntityDimensions> adult,
        @Nullable Map<Pose, EntityDimensions> baby) {

    public EntityDimensions of(Pose pose, boolean asBaby) {
        Map<Pose, EntityDimensions> byPose = asBaby && baby != null ? baby : adult;
        EntityDimensions dimensions = byPose.get(pose);
        return dimensions != null ? dimensions : standing(byPose);
    }

    private static EntityDimensions standing(Map<Pose, EntityDimensions> byPose) {
        EntityDimensions standing = byPose.get(Pose.STANDING);
        if (standing == null) {
            throw new IllegalStateException("No dimensions of the standing pose");
        }
        return standing;
    }
}
