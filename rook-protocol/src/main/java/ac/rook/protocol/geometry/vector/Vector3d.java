/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.geometry.vector;

import ac.rook.protocol.geometry.direction.Axis;

public record Vector3d(double x, double y, double z) {
    public static final Vector3d ZERO = new Vector3d(0.0, 0.0, 0.0);

    public Vector3d immutable() {
        return this;
    }

    public boolean finite() {
        return finite(x, y, z);
    }

    public static boolean finite(double x, double y, double z) {
        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z);
    }

    public Vector3d add(Vector3d other) {
        return add(other.x(), other.y(), other.z());
    }

    public Vector3d add(double x, double y, double z) {
        return new Vector3d(this.x + x, this.y + y, this.z + z);
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ", " + z + ")";
    }

    public static Vector3d of(double x, double y, double z) {
        return new Vector3d(x, y, z);
    }

    public double get(Axis axis) {
        return axis.choose(x(), y(), z());
    }

    public double distanceToSquared(double x, double y, double z) {
        double toX = this.x - x;
        double toY = this.y - y;
        double toZ = this.z - z;
        return toX * toX + toY * toY + toZ * toZ;
    }
}
