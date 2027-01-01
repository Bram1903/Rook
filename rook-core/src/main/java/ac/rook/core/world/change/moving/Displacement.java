/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.moving;

import ac.rook.core.math.Span;
import ac.rook.protocol.geometry.direction.Axis;
import lombok.Getter;

@Getter
public final class Displacement {

    private final Span x = new Span(0.0);
    private final Span y = new Span(0.0);
    private final Span z = new Span(0.0);

    public void clear() {
        x.set(0.0);
        y.set(0.0);
        z.set(0.0);
    }

    public void addBothWays(double max) {
        x.add(-max, max);
        y.add(-max, max);
        z.add(-max, max);
    }

    public void add(Displacement displacement) {
        x.add(displacement.x.min(), displacement.x.max());
        y.add(displacement.y.min(), displacement.y.max());
        z.add(displacement.z.min(), displacement.z.max());
    }

    public void include(Displacement other) {
        x.include(other.x);
        y.include(other.y);
        z.include(other.z);
    }

    public boolean isZero() {
        return isZero(x) && isZero(y) && isZero(z);
    }

    public boolean mayBeSideways() {
        return !isZero(x) || !isZero(z);
    }

    public Span along(Axis axis) {
        return switch (axis) {
            case X -> x;
            case Y -> y;
            case Z -> z;
        };
    }

    private static boolean isZero(Span axis) {
        return axis.min() == 0.0 && axis.max() == 0.0;
    }
}
