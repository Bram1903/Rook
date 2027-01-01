/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.move;

import ac.rook.core.replay.world.entity.move.EntityPosition;

public record PlayerMove(EntityPosition from, EntityPosition to, boolean onGround) {

    public double distance() {
        double x = to.x() - from.x();
        double y = to.y() - from.y();
        double z = to.z() - from.z();
        return Math.sqrt(x * x + y * y + z * z);
    }

    public double horizontalDistance() {
        return Math.hypot(to.x() - from.x(), to.z() - from.z());
    }

    public double fallen() {
        return Math.max(0.0, from.y() - to.y());
    }
}
