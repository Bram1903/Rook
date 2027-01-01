/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.entity;

import java.util.List;

// the order of Pose, whose place is its id
public final class PoseIds {

    public List<Pose> all() {
        return List.of(
                Pose.STANDING,
                Pose.FALL_FLYING,
                Pose.SLEEPING,
                Pose.SWIMMING,
                Pose.SPIN_ATTACK,
                Pose.CROUCHING,
                Pose.LONG_JUMPING,
                Pose.DYING,
                Pose.CROAKING,
                Pose.USING_TONGUE,
                Pose.SITTING,
                Pose.ROARING,
                Pose.SNIFFING,
                Pose.EMERGING,
                Pose.DIGGING,
                Pose.SLIDING,
                Pose.SHOOTING,
                Pose.INHALING);
    }
}
