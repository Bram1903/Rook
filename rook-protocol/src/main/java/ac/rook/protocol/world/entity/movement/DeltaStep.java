/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.movement;

import ac.rook.protocol.geometry.vector.Vector3d;

public record DeltaStep(Vector3d delta, int ticks) {
    public DeltaStep {
        delta = delta.immutable();
    }

    public static DeltaStep of(Vector3d delta, int ticks) {
        return new DeltaStep(delta, ticks);
    }
}
