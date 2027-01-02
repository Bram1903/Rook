/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.ray.block;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Normal;
import ac.rook.core.math.ViewVector;
import ac.rook.core.ray.Ray;
import ac.rook.protocol.geometry.position.BlockPosition;
import lombok.Getter;

public final class BlockTraversal {

    private static final double END_OFFSET = -1.0E-7; // BlockGetter.traverseBlocks
    private static final double NEVER = Double.MAX_VALUE;
    private static final double MAX_BLOCKS = 1_024.0; // no attribute gives a reach past 64

    @Getter
    private int x;

    @Getter
    private int y;

    @Getter
    private int z;

    private int stepX;
    private int stepY;
    private int stepZ;
    private double deltaX;
    private double deltaY;
    private double deltaZ;
    private double nextX;
    private double nextY;
    private double nextZ;
    private boolean first;

    public void start(Ray ray, int eye, double distance) {
        PossiblePosition from = ray.eyes().at(eye);
        ViewVector look = ray.look();
        double scale = Normal.of(distance, look.length());
        start(
                from.minX(),
                from.minY(),
                from.minZ(),
                from.minX() + look.x() * scale,
                from.minY() + look.y() * scale,
                from.minZ() + look.z() * scale);
    }

    private void start(double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        double startX = lerp(fromX, toX);
        double startY = lerp(fromY, toY);
        double startZ = lerp(fromZ, toZ);
        double endX = lerp(toX, fromX);
        double endY = lerp(toY, fromY);
        double endZ = lerp(toZ, fromZ);
        x = BlockPosition.floor(startX);
        y = BlockPosition.floor(startY);
        z = BlockPosition.floor(startZ);
        stepX = (int) Math.signum(endX - startX);
        stepY = (int) Math.signum(endY - startY);
        stepZ = (int) Math.signum(endZ - startZ);
        deltaX = stepX == 0 ? NEVER : stepX / (endX - startX);
        deltaY = stepY == 0 ? NEVER : stepY / (endY - startY);
        deltaZ = stepZ == 0 ? NEVER : stepZ / (endZ - startZ);
        nextX = deltaX * (stepX > 0 ? 1.0 - fraction(startX) : fraction(startX));
        nextY = deltaY * (stepY > 0 ? 1.0 - fraction(startY) : fraction(startY));
        nextZ = deltaZ * (stepZ > 0 ? 1.0 - fraction(startZ) : fraction(startZ));
        first = true;
        if (!(Math.abs(endX - startX) + Math.abs(endY - startY) + Math.abs(endZ - startZ) <= MAX_BLOCKS)) {
            nextX = NEVER;
            nextY = NEVER;
            nextZ = NEVER;
        }
    }

    public boolean next() {
        if (first) {
            first = false;
            return true;
        }
        if (nextX > 1.0 && nextY > 1.0 && nextZ > 1.0) {
            return false;
        }
        if (nextX < nextY) {
            if (nextX < nextZ) {
                stepX();
            } else {
                stepZ();
            }
        } else if (nextY < nextZ) {
            stepY();
        } else {
            stepZ();
        }
        return true;
    }

    private void stepX() {
        x += stepX;
        nextX += deltaX;
    }

    private void stepZ() {
        z += stepZ;
        nextZ += deltaZ;
    }

    private void stepY() {
        y += stepY;
        nextY += deltaY;
    }

    private static double lerp(double from, double to) {
        return from + END_OFFSET * (to - from);
    }

    private static double fraction(double value) {
        return value - Math.floor(value);
    }
}
