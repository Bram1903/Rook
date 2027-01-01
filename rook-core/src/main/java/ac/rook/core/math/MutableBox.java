/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.math;

import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.BoxMath;
import lombok.Getter;

@Getter
public final class MutableBox implements BoxMath<MutableBox> {
    private double minX;
    private double minY;
    private double minZ;
    private double maxX;
    private double maxY;
    private double maxZ;

    private MutableBox(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
    }

    public static MutableBox empty() {
        return new MutableBox(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
    }

    public static MutableBox of(double x1, double y1, double z1, double x2, double y2, double z2) {
        return empty().between(x1, y1, z1, x2, y2, z2);
    }

    public static MutableBox of(AxisAlignedBox other) {
        return new MutableBox(other.minX(), other.minY(), other.minZ(), other.maxX(), other.maxY(), other.maxZ());
    }

    public MutableBox set(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
        return this;
    }

    public MutableBox set(AxisAlignedBox other) {
        return set(other.minX(), other.minY(), other.minZ(), other.maxX(), other.maxY(), other.maxZ());
    }

    public MutableBox expand(Area area) {
        return set(
                minX + area.x().min(),
                minY + area.y().min(),
                minZ + area.z().min(),
                maxX + area.x().max(),
                maxY + area.y().max(),
                maxZ + area.z().max());
    }

    public MutableBox shrink(Area area) {
        return set(
                minX + area.x().max(),
                minY + area.y().max(),
                minZ + area.z().max(),
                maxX + area.x().min(),
                maxY + area.y().min(),
                maxZ + area.z().min());
    }

    @Override
    public String toString() {
        return "MutableBox[minX=" + minX + ", minY=" + minY + ", minZ=" + minZ + ", maxX=" + maxX + ", maxY=" + maxY
                + ", maxZ=" + maxZ + "]";
    }

    @Override
    public MutableBox between(double x1, double y1, double z1, double x2, double y2, double z2) {
        return set(
                Math.min(x1, x2),
                Math.min(y1, y2),
                Math.min(z1, z2),
                Math.max(x1, x2),
                Math.max(y1, y2),
                Math.max(z1, z2));
    }
}
