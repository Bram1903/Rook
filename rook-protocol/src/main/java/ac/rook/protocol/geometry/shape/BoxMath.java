/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.geometry.shape;

// the operations of AABB. A Box returns a new one, a mutable box changes itself
public interface BoxMath<B extends AxisAlignedBox> extends AxisAlignedBox {

    // the box between two corners, in any order
    B between(double x1, double y1, double z1, double x2, double y2, double z2);

    default B move(double x, double y, double z) {
        return between(minX() + x, minY() + y, minZ() + z, maxX() + x, maxY() + y, maxZ() + z);
    }

    default B inflate(double x, double y, double z) {
        return between(minX() - x, minY() - y, minZ() - z, maxX() + x, maxY() + y, maxZ() + z);
    }

    default B inflate(double amount) {
        return inflate(amount, amount, amount);
    }

    default B deflate(double x, double y, double z) {
        return inflate(-x, -y, -z);
    }

    default B deflate(double amount) {
        return inflate(-amount);
    }

    default B expandTowards(double x, double y, double z) {
        return between(
                x < 0.0 ? minX() + x : minX(),
                y < 0.0 ? minY() + y : minY(),
                z < 0.0 ? minZ() + z : minZ(),
                x > 0.0 ? maxX() + x : maxX(),
                y > 0.0 ? maxY() + y : maxY(),
                z > 0.0 ? maxZ() + z : maxZ());
    }

    default B intersect(AxisAlignedBox other) {
        return between(
                Math.max(minX(), other.minX()),
                Math.max(minY(), other.minY()),
                Math.max(minZ(), other.minZ()),
                Math.min(maxX(), other.maxX()),
                Math.min(maxY(), other.maxY()),
                Math.min(maxZ(), other.maxZ()));
    }

    default B minmax(AxisAlignedBox other) {
        return between(
                Math.min(minX(), other.minX()),
                Math.min(minY(), other.minY()),
                Math.min(minZ(), other.minZ()),
                Math.max(maxX(), other.maxX()),
                Math.max(maxY(), other.maxY()),
                Math.max(maxZ(), other.maxZ()));
    }
}
