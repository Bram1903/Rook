/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.math;

import ac.rook.protocol.geometry.rotation.Sine;
import lombok.AccessLevel;
import lombok.Getter;

@Getter
public final class ViewVector {

    @Getter(AccessLevel.NONE)
    private final Sine sine;

    private double x;
    private double y;
    private double z;

    public ViewVector(Sine sine) {
        this.sine = sine;
    }

    public ViewVector calculate(float pitch, float yaw) {
        float pitchRadians = Degrees.toRadians(pitch);
        float yawRadians = Degrees.toRadians(-yaw);
        float yawCos = sine.cos(yawRadians);
        float yawSin = sine.sin(yawRadians);
        float pitchCos = sine.cos(pitchRadians);
        float pitchSin = sine.sin(pitchRadians);
        x = yawSin * pitchCos;
        y = -pitchSin;
        z = yawCos * pitchCos;
        return this;
    }

    public double length() {
        return Math.sqrt(x * x + y * y + z * z);
    }

    // Mth.sin and Mth.cos are both 0 for a yaw past their table, and such a look reaches only what the eye is in
    public double distance(double lengths) {
        return lengths == Double.POSITIVE_INFINITY ? lengths : lengths * length();
    }
}
