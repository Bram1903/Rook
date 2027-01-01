/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.geometry.shape;

import ac.rook.protocol.geometry.vector.Vector3d;

public record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ)
        implements BoxMath<Box> {
    public static Box of(double x1, double y1, double z1, double x2, double y2, double z2) {
        return new Box(
                Math.min(x1, x2),
                Math.min(y1, y2),
                Math.min(z1, z2),
                Math.max(x1, x2),
                Math.max(y1, y2),
                Math.max(z1, z2));
    }

    @Override
    public Box between(double x1, double y1, double z1, double x2, double y2, double z2) {
        return of(x1, y1, z1, x2, y2, z2);
    }

    public static Box ofSize(Vector3d center, double xSize, double ySize, double zSize) {
        return of(
                center.x() - xSize / 2.0,
                center.y() - ySize / 2.0,
                center.z() - zSize / 2.0,
                center.x() + xSize / 2.0,
                center.y() + ySize / 2.0,
                center.z() + zSize / 2.0);
    }
}
