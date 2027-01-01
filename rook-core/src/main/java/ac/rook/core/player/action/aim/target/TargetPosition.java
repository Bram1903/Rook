/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.target;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

@Getter
public final class TargetPosition {

    private static final double BLOCK_SIZE = 1.0;

    private final PossiblePosition bottom = new PossiblePosition();
    private double halfWidth;
    private double height;
    private boolean known;

    void set(@Nullable TrackedEntity target, PossiblePosition eyes, long tick) {
        known = target != null && !target.present().isFalse() && !eyes.isInverted();
        if (!known) {
            return;
        }
        PossiblePosition at = target.clientPosition(tick);
        target.dimensions().boundingBox(at, bottom);
        halfWidth = bottom.maxX() - at.maxX();
        height = bottom.maxY() - at.maxY();
        bottom.set(at);
        fromEyes(eyes);
        known = height > 0.0;
    }

    public void clear() {
        known = false;
    }

    public void setBlock(int x, int y, int z, PossiblePosition eyes) {
        known = !eyes.isInverted();
        halfWidth = BLOCK_SIZE / 2.0;
        height = BLOCK_SIZE;
        bottom.set(x + BLOCK_SIZE / 2.0, y, z + BLOCK_SIZE / 2.0);
        fromEyes(eyes);
    }

    private void fromEyes(PossiblePosition eyes) {
        bottom.set(
                bottom.minX() - eyes.maxX(),
                bottom.minY() - eyes.maxY(),
                bottom.minZ() - eyes.maxZ(),
                bottom.maxX() - eyes.minX(),
                bottom.maxY() - eyes.minY(),
                bottom.maxZ() - eyes.minZ());
    }

    public double distance() {
        return known ? Math.hypot(Math.hypot(bottom.centerX(), bottom.centerZ()), bottom.centerY()) : Double.MAX_VALUE;
    }
}
