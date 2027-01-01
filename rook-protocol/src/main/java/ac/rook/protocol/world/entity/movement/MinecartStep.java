/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.movement;

import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;

public record MinecartStep(Vector3d position, Vector3d motion, Rotation rotation, float weight) {
    public MinecartStep {
        position = position.immutable();
        motion = motion.immutable();
    }

    public static MinecartStep of(Vector3d position, Vector3d motion, Rotation rotation, float weight) {
        return new MinecartStep(position, motion, rotation, weight);
    }
}
