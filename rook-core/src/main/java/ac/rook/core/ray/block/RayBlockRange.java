/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.ray.block;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.BlockRange;
import ac.rook.core.ray.Ray;

public final class RayBlockRange {

    private final PossiblePosition box = new PossiblePosition();
    private final BlockRange blocks = new BlockRange();

    public BlockRange of(Ray ray, PossiblePosition eye, double distance) {
        if (eye.isInverted() || eye.tooWide()) {
            return blocks.clear();
        }
        ray.bounds(eye, box.clear(), distance);
        return blocks.set(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
    }
}
