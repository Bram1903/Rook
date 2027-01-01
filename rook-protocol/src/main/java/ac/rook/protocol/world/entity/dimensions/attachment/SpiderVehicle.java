/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.attachment;

import ac.rook.protocol.geometry.vector.Vector3d;
import org.jspecify.annotations.Nullable;

public final class SpiderVehicle {
    private static final double SPIDER = 0.3125;
    private static final double CAVE_SPIDER = 0.21875;

    public @Nullable Vector3d point(boolean caveSpider, float width, float scale, float vehicleWidth) {
        if (vehicleWidth > width) {
            return null;
        }
        return Vector3d.of(0.0, (caveSpider ? CAVE_SPIDER : SPIDER) * scale, 0.0);
    }
}
