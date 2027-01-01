/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.ray;

// one axis of AABB.clip
final class AxisClip {

    private double direction;
    private double nearFace;
    private double farFace;
    private double frontEye;
    private double backEye;

    void set(double eyeMin, double eyeMax, double targetMin, double targetMax, double direction) {
        boolean forward = direction >= 0.0;
        this.direction = direction;
        nearFace = forward ? targetMin : targetMax;
        farFace = forward ? targetMax : targetMin;
        frontEye = forward ? eyeMax : eyeMin;
        backEye = forward ? eyeMin : eyeMax;
    }

    double firstEnter() {
        return direction == 0.0 ? Double.NEGATIVE_INFINITY : (nearFace - frontEye) / direction;
    }

    double lastEnter() {
        return direction == 0.0 ? Double.NEGATIVE_INFINITY : (nearFace - backEye) / direction;
    }

    double firstExit() {
        return direction == 0.0 ? alongside(containsEveryEye()) : (farFace - frontEye) / direction;
    }

    private boolean containsEveryEye() {
        return backEye >= nearFace && frontEye <= farFace;
    }

    double lastExit() {
        return direction == 0.0 ? alongside(containsAnyEye()) : (farFace - backEye) / direction;
    }

    private boolean containsAnyEye() {
        return frontEye >= nearFace && backEye <= farFace;
    }

    boolean entersAt(int side) {
        return direction > 0.0 ? side < 0 : side > 0;
    }

    private static double alongside(boolean inside) {
        return inside ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY;
    }
}
