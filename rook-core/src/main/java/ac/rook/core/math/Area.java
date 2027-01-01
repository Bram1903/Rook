/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.math;

import ac.rook.protocol.geometry.vector.Vector3d;
import lombok.Getter;

@Getter
public final class Area {

    private final Span x = new Span();
    private final Span y = new Span();
    private final Span z = new Span();

    public Area set(double x, double y, double z) {
        this.x.set(x);
        this.y.set(y);
        this.z.set(z);
        return this;
    }

    public Area set(Area other) {
        x.set(other.x);
        y.set(other.y);
        z.set(other.z);
        return this;
    }

    public Area clear() {
        x.clear();
        y.clear();
        z.clear();
        return this;
    }

    public Area add(Area other) {
        x.add(other.x.min(), other.x.max());
        y.add(other.y.min(), other.y.max());
        z.add(other.z.min(), other.z.max());
        return this;
    }

    public Area include(Area other) {
        x.include(other.x);
        y.include(other.y);
        z.include(other.z);
        return this;
    }

    public boolean isPoint() {
        return x.isPoint() && y.isPoint() && z.isPoint();
    }

    public boolean sameAs(Area other) {
        return x.sameAs(other.x) && y.sameAs(other.y) && z.sameAs(other.z);
    }

    public Vector3d middle() {
        return Vector3d.of(x.middle(), y.middle(), z.middle());
    }

    public double distanceTo(double x, double y, double z) {
        double outsideX = this.x.distanceTo(x);
        double outsideY = this.y.distanceTo(y);
        double outsideZ = this.z.distanceTo(z);
        return Math.sqrt(outsideX * outsideX + outsideY * outsideY + outsideZ * outsideZ);
    }

    @Override
    public String toString() {
        return "x " + x + ", y " + y + ", z " + z;
    }
}
