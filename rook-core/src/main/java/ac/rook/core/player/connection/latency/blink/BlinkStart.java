/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.latency.blink;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.replica.movement.position.SentPosition;

public final class BlinkStart {

    private double x;
    private double y;
    private double z;
    private double lastX;
    private double lastY;
    private double lastZ;

    public void tickEnd(SentPosition at, int burst) {
        if (burst <= 1) {
            x = lastX;
            y = lastY;
            z = lastZ;
        }
        lastX = at.x();
        lastY = at.y();
        lastZ = at.z();
    }

    public void applyTo(PossiblePosition box) {
        box.move(lastX - x, lastY - y, lastZ - z);
    }
}
