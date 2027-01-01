/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.update;

import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;
import lombok.Getter;

@Getter
public final class PossiblePosition {

    private static final double MAX_WIDTH = 16.0;

    private double minX;
    private double minY;
    private double minZ;
    private double maxX;
    private double maxY;
    private double maxZ;

    public PossiblePosition() {}

    public PossiblePosition(double x, double y, double z) {
        set(x, y, z);
    }

    public PossiblePosition(PossiblePosition other) {
        set(other);
    }

    public PossiblePosition set(double x, double y, double z) {
        return set(x, y, z, x, y, z);
    }

    public PossiblePosition set(PossiblePosition other) {
        return set(other.minX, other.minY, other.minZ, other.maxX, other.maxY, other.maxZ);
    }

    public PossiblePosition set(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
        return this;
    }

    public PossiblePosition include(double x, double y, double z) {
        minX = Math.min(minX, x);
        minY = Math.min(minY, y);
        minZ = Math.min(minZ, z);
        maxX = Math.max(maxX, x);
        maxY = Math.max(maxY, y);
        maxZ = Math.max(maxZ, z);
        return this;
    }

    public PossiblePosition include(PossiblePosition other) {
        minX = Math.min(minX, other.minX);
        minY = Math.min(minY, other.minY);
        minZ = Math.min(minZ, other.minZ);
        maxX = Math.max(maxX, other.maxX);
        maxY = Math.max(maxY, other.maxY);
        maxZ = Math.max(maxZ, other.maxZ);
        return this;
    }

    public PossiblePosition intersect(PossiblePosition other) {
        return set(
                Math.max(minX, other.minX),
                Math.max(minY, other.minY),
                Math.max(minZ, other.minZ),
                Math.min(maxX, other.maxX),
                Math.min(maxY, other.maxY),
                Math.min(maxZ, other.maxZ));
    }

    public PossiblePosition clear() {
        double infinity = Double.POSITIVE_INFINITY;
        return set(infinity, infinity, infinity, -infinity, -infinity, -infinity);
    }

    public PossiblePosition includePart(PossiblePosition other, double part) {
        return set(
                minX - part * Math.max(0.0, minX - other.minX),
                minY - part * Math.max(0.0, minY - other.minY),
                minZ - part * Math.max(0.0, minZ - other.minZ),
                maxX + part * Math.max(0.0, other.maxX - maxX),
                maxY + part * Math.max(0.0, other.maxY - maxY),
                maxZ + part * Math.max(0.0, other.maxZ - maxZ));
    }

    public PossiblePosition inflate(double amount) {
        return set(minX - amount, minY - amount, minZ - amount, maxX + amount, maxY + amount, maxZ + amount);
    }

    public PossiblePosition move(double x, double y, double z) {
        return set(minX + x, minY + y, minZ + z, maxX + x, maxY + y, maxZ + z);
    }

    public PossiblePosition floor() {
        return set(
                Math.floor(minX),
                Math.floor(minY),
                Math.floor(minZ),
                Math.floor(maxX),
                Math.floor(maxY),
                Math.floor(maxZ));
    }

    // Shulker.setPos
    public PossiblePosition inMiddleOfBlock() {
        return set(
                Math.floor(minX) + 0.5,
                Math.floor(minY + 0.5),
                Math.floor(minZ) + 0.5,
                Math.floor(maxX) + 0.5,
                Math.floor(maxY + 0.5),
                Math.floor(maxZ) + 0.5);
    }

    public boolean isInverted() {
        return minX > maxX || minY > maxY || minZ > maxZ;
    }

    public double centerX() {
        return (minX + maxX) / 2.0;
    }

    public double centerY() {
        return (minY + maxY) / 2.0;
    }

    public double centerZ() {
        return (minZ + maxZ) / 2.0;
    }

    public boolean isPoint() {
        return minX == maxX && minY == maxY && minZ == maxZ;
    }

    // Vec3.equals, which compares with Double.compare, on every corner
    public boolean sameAs(PossiblePosition other) {
        return Double.compare(minX, other.minX) == 0
                && Double.compare(minY, other.minY) == 0
                && Double.compare(minZ, other.minZ) == 0
                && Double.compare(maxX, other.maxX) == 0
                && Double.compare(maxY, other.maxY) == 0
                && Double.compare(maxZ, other.maxZ) == 0;
    }

    public TriState samePoint(PossiblePosition other) {
        if (isPoint() && other.isPoint()) {
            return TriState.of(sameAs(other));
        }
        boolean separated = maxX < other.minX
                || other.maxX < minX
                || maxY < other.minY
                || other.maxY < minY
                || maxZ < other.minZ
                || other.maxZ < minZ;
        return separated ? TriState.FALSE : TriState.UNKNOWN;
    }

    public boolean contains(PossiblePosition other) {
        return minX <= other.minX
                && other.maxX <= maxX
                && minY <= other.minY
                && other.maxY <= maxY
                && minZ <= other.minZ
                && other.maxZ <= maxZ;
    }

    public boolean tooWide() {
        return widerThan(MAX_WIDTH);
    }

    public boolean widerThan(double distance) {
        double x = maxX - minX;
        double y = maxY - minY;
        double z = maxZ - minZ;
        return x * x + y * y + z * z > distance * distance;
    }

    public boolean intersects(AxisAlignedBox box, double sideways, double below, double above) {
        return minX - sideways < box.maxX()
                && maxX + sideways > box.minX()
                && minY - below < box.maxY()
                && maxY + above > box.minY()
                && minZ - sideways < box.maxZ()
                && maxZ + sideways > box.minZ();
    }

    // Vec3.distanceToSqr from the point beside the one given for every position of the box, whose nearest and
    // farthest positions bound the rest
    public TriState fartherThan(PossiblePosition point, double distanceSquared) {
        double nearX = point.minX - Math.clamp(point.minX, minX, maxX);
        double nearY = point.minY - Math.clamp(point.minY, minY, maxY);
        double nearZ = point.minZ - Math.clamp(point.minZ, minZ, maxZ);
        if (nearX * nearX + nearY * nearY + nearZ * nearZ > distanceSquared) {
            return TriState.TRUE;
        }
        double farX = Math.max(point.minX - minX, maxX - point.minX);
        double farY = Math.max(point.minY - minY, maxY - point.minY);
        double farZ = Math.max(point.minZ - minZ, maxZ - point.minZ);
        return farX * farX + farY * farY + farZ * farZ > distanceSquared ? TriState.UNKNOWN : TriState.FALSE;
    }

    // Mth.lerp on each corner. A corner rounds on its own, so a point between two corners may land a few units in the
    // last place past them, which the box is grown by. The box may be either end
    public PossiblePosition lerp(double alpha, PossiblePosition from, PossiblePosition to) {
        if (from.isPoint() && to.isPoint()) {
            return set(
                    lerp(alpha, from.minX, to.minX), lerp(alpha, from.minY, to.minY), lerp(alpha, from.minZ, to.minZ));
        }
        double x = rounding(from.minX, from.maxX, to.minX, to.maxX);
        double y = rounding(from.minY, from.maxY, to.minY, to.maxY);
        double z = rounding(from.minZ, from.maxZ, to.minZ, to.maxZ);
        return set(
                lerp(alpha, from.minX, to.minX) - x,
                lerp(alpha, from.minY, to.minY) - y,
                lerp(alpha, from.minZ, to.minZ) - z,
                lerp(alpha, from.maxX, to.maxX) + x,
                lerp(alpha, from.maxY, to.maxY) + y,
                lerp(alpha, from.maxZ, to.maxZ) + z);
    }

    public PossiblePosition roundedFrom(PossiblePosition box) {
        double largest = Math.max(
                Math.max(Math.abs(box.minX), Math.abs(box.maxX)),
                Math.max(
                        Math.max(Math.abs(box.minY), Math.abs(box.maxY)),
                        Math.max(Math.abs(box.minZ), Math.abs(box.maxZ))));
        return set(box).inflate(4.0 * Math.ulp(largest));
    }

    @Override
    public String toString() {
        return "[" + minX + ", " + minY + ", " + minZ + " to " + maxX + ", " + maxY + ", " + maxZ + "]";
    }

    public Box toBox() {
        return new Box(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static double lerp(double alpha, double start, double end) {
        return start + alpha * (end - start);
    }

    private static double rounding(double first, double second, double third, double fourth) {
        double largest =
                Math.max(Math.max(Math.abs(first), Math.abs(second)), Math.max(Math.abs(third), Math.abs(fourth)));
        return 4.0 * Math.ulp(2.0 * largest);
    }
}
