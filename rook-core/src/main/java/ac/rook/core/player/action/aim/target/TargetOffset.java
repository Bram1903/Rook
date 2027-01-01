/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.target;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Degrees;
import ac.rook.core.math.Span;
import lombok.AccessLevel;
import lombok.Getter;

@Getter
public final class TargetOffset {

    private final AimOffset middle = new AimOffset();
    private final AimOffset nearest = new AimOffset();
    private final Span height = new Span(); // from 0 at the bottom to 1 at the top, infinite when rotated the other way

    @Getter(AccessLevel.NONE)
    private final Span x = new Span();

    @Getter(AccessLevel.NONE)
    private final Span y = new Span();

    @Getter(AccessLevel.NONE)
    private final Span z = new Span();

    public boolean set(float yaw, float pitch, TargetPosition target) {
        if (!target.known()) {
            return false;
        }
        toBottom(target.bottom());
        setHeight(yaw, pitch, target.height());
        y.add(target.height() / 2.0, target.height() / 2.0);
        middle.set(yaw, pitch, x, y, z);

        toBottom(target.bottom());
        toNearest(x, -target.halfWidth(), target.halfWidth());
        toNearest(y, 0.0, target.height());
        toNearest(z, -target.halfWidth(), target.halfWidth());
        nearest.set(yaw, pitch, x, y, z);
        return middle.yaw().width() < Degrees.HALF_CIRCLE;
    }

    private void toBottom(PossiblePosition bottom) {
        x.set(bottom.minX(), bottom.maxX());
        y.set(bottom.minY(), bottom.maxY());
        z.set(bottom.minZ(), bottom.maxZ());
    }

    // AABB.getNearestPoint
    private static void toNearest(Span axis, double from, double to) {
        axis.set(
                Math.clamp(0.0, axis.min() + from, axis.min() + to),
                Math.clamp(0.0, axis.max() + from, axis.max() + to));
    }

    private void setHeight(float yaw, float pitch, double targetHeight) {
        double radians = Math.toRadians(yaw);
        double alongX = -Math.sin(radians);
        double alongZ = Math.cos(radians);
        double near = Math.min(x.min() * alongX, x.max() * alongX) + Math.min(z.min() * alongZ, z.max() * alongZ);
        double far = Math.max(x.min() * alongX, x.max() * alongX) + Math.max(z.min() * alongZ, z.max() * alongZ);
        if (near <= 0.0) {
            height.set(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
            return;
        }
        double fall = Math.tan(Math.toRadians(pitch));
        double lowest = -Math.max(fall * near, fall * far) - y.max();
        double highest = -Math.min(fall * near, fall * far) - y.min();
        height.set(lowest / targetHeight, highest / targetHeight);
    }
}
