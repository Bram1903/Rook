/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.ray;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.ViewVector;
import ac.rook.protocol.geometry.direction.Direction;

public final class BoxClip {

    public static final double NO_HIT = Double.POSITIVE_INFINITY;

    private final AxisClip x = new AxisClip();
    private final AxisClip y = new AxisClip();
    private final AxisClip z = new AxisClip();

    public BoxClip set(PossiblePosition eye, ViewVector look, PossiblePosition target, double inflation) {
        x.set(eye.minX(), eye.maxX(), target.minX() - inflation, target.maxX() + inflation, look.x());
        y.set(eye.minY(), eye.maxY(), target.minY() - inflation, target.maxY() + inflation, look.y());
        z.set(eye.minZ(), eye.maxZ(), target.minZ() - inflation, target.maxZ() + inflation, look.z());
        return this;
    }

    public double nearest() {
        double enter = enter(x.firstEnter(), y.firstEnter(), z.firstEnter());
        return enter <= exit(x.lastExit(), y.lastExit(), z.lastExit()) ? enter : NO_HIT;
    }

    public double certainDistance() {
        double enter = enter(x.lastEnter(), y.lastEnter(), z.lastEnter());
        return enter <= exit(x.firstExit(), y.firstExit(), z.firstExit()) ? enter : NO_HIT;
    }

    public double lastExit() {
        return nearest() == NO_HIT ? NO_HIT : exit(x.lastExit(), y.lastExit(), z.lastExit());
    }

    public boolean mayHitFace(Direction face) {
        double nearest = nearest();
        if (nearest == 0.0) {
            return true;
        }
        return nearest != NO_HIT && mayEnter(face);
    }

    private boolean mayEnter(Direction face) {
        return switch (face.axis()) {
            case X -> x.entersAt(face.stepX()) && mayEnterLast(x, y, z);
            case Y -> y.entersAt(face.stepY()) && mayEnterLast(y, x, z);
            case Z -> z.entersAt(face.stepZ()) && mayEnterLast(z, x, y);
        };
    }

    private static double enter(double x, double y, double z) {
        return Math.max(0.0, Math.max(x, Math.max(y, z)));
    }

    private static double exit(double x, double y, double z) {
        return Math.min(x, Math.min(y, z));
    }

    private static boolean mayEnterLast(AxisClip axis, AxisClip second, AxisClip third) {
        return axis.lastEnter() >= Math.max(second.firstEnter(), third.firstEnter());
    }
}
