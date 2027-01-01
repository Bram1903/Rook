/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.handler.target;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Area;

public record PositionDelta(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

    public static PositionDelta of(Area motion) {
        return new PositionDelta(
                motion.x().min(),
                motion.y().min(),
                motion.z().min(),
                motion.x().max(),
                motion.y().max(),
                motion.z().max());
    }

    static PositionDelta between(PossiblePosition from, PossiblePosition to) {
        return new PositionDelta(
                to.minX() - from.maxX(),
                to.minY() - from.maxY(),
                to.minZ() - from.maxZ(),
                to.maxX() - from.minX(),
                to.maxY() - from.minY(),
                to.maxZ() - from.minZ());
    }

    public void addTo(PossiblePosition box) {
        box.set(
                box.minX() + Math.min(0.0, minX),
                box.minY() + Math.min(0.0, minY),
                box.minZ() + Math.min(0.0, minZ),
                box.maxX() + Math.max(0.0, maxX),
                box.maxY() + Math.max(0.0, maxY),
                box.maxZ() + Math.max(0.0, maxZ));
    }
}
