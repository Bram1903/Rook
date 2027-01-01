/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.target;

import ac.rook.core.math.Degrees;
import ac.rook.core.math.Span;
import lombok.Getter;

// how many degrees a rotation is off a point. A range, since the client may have the point in more than one place
@Getter
public final class AimOffset {

    private static final float YAW_OF_X = 90.0F; // a yaw of 0 is along z

    private final Span yaw = new Span();
    private final Span pitch = new Span();

    void set(float yaw, float pitch, Span x, Span y, Span z) {
        this.yaw.clear();
        this.pitch.clear();
        double nearestX = Math.clamp(0.0, x.min(), x.max());
        double nearestZ = Math.clamp(0.0, z.min(), z.max());
        if (nearestX == 0.0 && nearestZ == 0.0) {
            this.yaw.set(-Degrees.HALF_CIRCLE, Degrees.HALF_CIRCLE);
        } else {
            includeYaw(x.min(), z.min(), yaw);
            includeYaw(x.min(), z.max(), yaw);
            includeYaw(x.max(), z.min(), yaw);
            includeYaw(x.max(), z.max(), yaw);
        }
        double nearest = Math.hypot(nearestX, nearestZ);
        double farthest = Math.hypot(
                Math.max(Math.abs(x.min()), Math.abs(x.max())), Math.max(Math.abs(z.min()), Math.abs(z.max())));
        includePitch(y.min(), nearest, pitch);
        includePitch(y.min(), farthest, pitch);
        includePitch(y.max(), nearest, pitch);
        includePitch(y.max(), farthest, pitch);
    }

    private void includeYaw(double x, double z, float rotation) {
        double offset = Degrees.wrap(rotation - (Math.toDegrees(Math.atan2(z, x)) - YAW_OF_X));
        yaw.include(yaw.isEmpty() ? offset : yaw.min() + Degrees.wrap(offset - yaw.min()));
    }

    private void includePitch(double y, double distance, float rotation) {
        pitch.include(rotation + Math.toDegrees(Math.atan2(y, distance)));
    }
}
