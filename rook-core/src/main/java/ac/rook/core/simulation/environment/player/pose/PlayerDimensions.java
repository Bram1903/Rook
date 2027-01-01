/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player.pose;

import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.EntityDimensions;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsContext;
import lombok.Getter;

import java.util.Objects;

@Getter
final class PlayerDimensions {

    private final GameData data;
    private double scale = Double.NaN;
    private float halfWidth;
    private float standingHeight;
    private float crouchingHeight;
    private float minHeight;
    private float minEye;
    private float crouchingEye;
    private float maxEye;
    private float dyingHalfWidth;
    private float dyingHeight;
    private float sleepingHalfWidth;
    private float sleepingHeight;
    private float sleepingEye;

    PlayerDimensions(GameData data) {
        this.data = data;
    }

    PlayerDimensions at(double scale) {
        if (Double.compare(this.scale, scale) == 0) {
            return this;
        }
        this.scale = scale;
        Scaled scaled = new Scaled(scale);
        EntityDimensions standing = of(Pose.STANDING, scaled);
        EntityDimensions crouching = of(Pose.CROUCHING, scaled);
        EntityDimensions swimming = of(Pose.SWIMMING, scaled);
        EntityDimensions dying = of(Pose.DYING, scaled);
        EntityDimensions sleeping = of(Pose.SLEEPING, scaled);
        halfWidth = standing.width() / 2.0F;
        standingHeight = standing.height();
        crouchingHeight = crouching.height();
        minHeight = Math.min(swimming.height(), Math.min(crouching.height(), standing.height()));
        minEye = Math.min(swimming.eyeHeight(), Math.min(crouching.eyeHeight(), standing.eyeHeight()));
        crouchingEye = Math.min(crouching.eyeHeight(), standing.eyeHeight());
        maxEye = Math.max(swimming.eyeHeight(), Math.max(crouching.eyeHeight(), standing.eyeHeight()));
        dyingHalfWidth = dying.width() / 2.0F;
        dyingHeight = dying.height();
        sleepingHalfWidth = sleeping.width() / 2.0F;
        sleepingHeight = sleeping.height();
        sleepingEye = sleeping.eyeHeight();
        return this;
    }

    private EntityDimensions of(Pose pose, Scaled scaled) {
        return Objects.requireNonNull(data.dimensions(EntityType.PLAYER, pose, scaled));
    }

    private record Scaled(double scale) implements EntityDimensionsContext {}
}
