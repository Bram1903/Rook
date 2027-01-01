/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.geometry.shape;

public interface AxisAlignedBox {

    double minX();

    double minY();

    double minZ();

    double maxX();

    double maxY();

    double maxZ();

    default double centerX() {
        return (minX() + maxX()) / 2.0;
    }

    default double centerY() {
        return (minY() + maxY()) / 2.0;
    }

    default double centerZ() {
        return (minZ() + maxZ()) / 2.0;
    }

    default boolean intersects(AxisAlignedBox other) {
        return intersects(other.minX(), other.minY(), other.minZ(), other.maxX(), other.maxY(), other.maxZ());
    }

    default boolean intersects(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return minX() < maxX && maxX() > minX && minY() < maxY && maxY() > minY && minZ() < maxZ && maxZ() > minZ;
    }

    default boolean contains(double x, double y, double z) {
        return x >= minX() && x < maxX() && y >= minY() && y < maxY() && z >= minZ() && z < maxZ();
    }
}
