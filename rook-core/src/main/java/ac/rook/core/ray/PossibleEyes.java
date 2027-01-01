/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.ray;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.protocol.geometry.direction.Direction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class PossibleEyes {

    public static final double INSIDE = 0.01; // VoxelShape.clip, a thousandth of the way to the end of the look

    private final List<PossiblePosition> eyes = new ArrayList<>();
    private double[] heights = new double[8];
    private int count;
    private int sentCount;
    private int heightCount;

    PossibleEyes() {}

    public void clear() {
        count = 0;
        sentCount = 0;
        clearHeights();
    }

    public void clearHeights() {
        heightCount = 0;
    }

    public void addHeight(double height) {
        if (heightCount == heights.length) {
            heights = Arrays.copyOf(heights, heightCount * 2);
        }
        heights[heightCount++] = height;
    }

    public void addFeet(PossiblePosition feet) {
        addFeet(feet.minX(), feet.minY(), feet.minZ(), feet.maxX(), feet.maxY(), feet.maxZ());
    }

    public void addFeet(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        for (int index = 0; index < heightCount; index++) {
            double height = heights[index];
            next().set(minX, minY + height, minZ, maxX, maxY + height, maxZ);
        }
        sentCount = count;
    }

    // a place the server does not know of yet, added behind all that it knows
    public void addUnsentFeet(PossiblePosition feet) {
        int sent = sentCount;
        addFeet(feet);
        sentCount = sent;
    }

    private PossiblePosition next() {
        if (count == eyes.size()) {
            eyes.add(new PossiblePosition());
        }
        return eyes.get(count++);
    }

    public int count() {
        return count;
    }

    public PossiblePosition at(int index) {
        return eyes.get(index);
    }

    public boolean unsent(int index) {
        return index >= sentCount;
    }

    // a look from in front of the face, or from inside the target, which VoxelShape.clip hits on any face
    public boolean maySeeFace(PossiblePosition target, Direction face) {
        for (int index = 0; index < count(); index++) {
            PossiblePosition at = at(index);
            if (inFront(at, target, face) || minDistance(at, target) <= INSIDE) {
                return true;
            }
        }
        return false;
    }

    // a face anywhere within the block, which only an eye past the far side of it cannot meet
    public boolean maySeeFaceWithin(PossiblePosition block, Direction face) {
        for (int index = 0; index < count(); index++) {
            PossiblePosition at = at(index);
            if (!isPast(at, block, face) || minDistance(at, block) <= INSIDE) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPast(PossiblePosition eye, PossiblePosition block, Direction face) {
        return switch (face) {
            case WEST -> eye.minX() > block.maxX();
            case EAST -> eye.maxX() < block.minX();
            case DOWN -> eye.minY() > block.maxY();
            case UP -> eye.maxY() < block.minY();
            case NORTH -> eye.minZ() > block.maxZ();
            case SOUTH -> eye.maxZ() < block.minZ();
        };
    }

    private static boolean inFront(PossiblePosition eye, PossiblePosition target, Direction face) {
        return switch (face) {
            case WEST -> eye.minX() <= target.minX();
            case EAST -> eye.maxX() >= target.maxX();
            case DOWN -> eye.minY() <= target.minY();
            case UP -> eye.maxY() >= target.maxY();
            case NORTH -> eye.minZ() <= target.minZ();
            case SOUTH -> eye.maxZ() >= target.maxZ();
        };
    }

    public double minDistance(PossiblePosition target) {
        return minDistance(target, count);
    }

    public double minSentDistance(PossiblePosition target) {
        return minDistance(target, sentCount);
    }

    private double minDistance(PossiblePosition target, int of) {
        double nearest = Ray.NO_HIT;
        for (int index = 0; index < of; index++) {
            nearest = Math.min(nearest, minDistance(at(index), target));
        }
        return nearest;
    }

    public double maxDistance(PossiblePosition target) {
        double max = 0.0;
        for (int index = 0; index < count(); index++) {
            max = Math.max(max, maxDistance(at(index), target));
        }
        return max;
    }

    @Override
    public String toString() {
        return "eyes " + eyes.subList(0, count);
    }

    private static double minDistance(PossiblePosition eye, PossiblePosition target) {
        double x = Math.max(0.0, Math.max(target.minX() - eye.maxX(), eye.minX() - target.maxX()));
        double y = Math.max(0.0, Math.max(target.minY() - eye.maxY(), eye.minY() - target.maxY()));
        double z = Math.max(0.0, Math.max(target.minZ() - eye.maxZ(), eye.minZ() - target.maxZ()));
        return Math.sqrt(x * x + y * y + z * z);
    }

    private static double maxDistance(PossiblePosition eye, PossiblePosition target) {
        double x = Math.max(target.maxX() - eye.minX(), eye.maxX() - target.minX());
        double y = Math.max(target.maxY() - eye.minY(), eye.maxY() - target.minY());
        double z = Math.max(target.maxZ() - eye.minZ(), eye.maxZ() - target.minZ());
        return Math.sqrt(x * x + y * y + z * z);
    }
}
