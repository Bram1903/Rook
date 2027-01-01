/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.step;

import ac.rook.protocol.geometry.shape.Box;

import java.util.Arrays;
import java.util.List;
import java.util.stream.DoubleStream;

// VoxelShape.getCoords: the heights of the lines of a collider
final class ColliderHeights {

    private static final double PRECISION = 1.0E-7; // Shapes.findBits
    private static final int GRIDS = 4; // Shapes.findBits cuts a side into 1, 2, 4 or 8

    private ColliderHeights() {}

    static double[] of(List<Box> parts) {
        return parts.stream()
                .flatMapToDouble(ColliderHeights::of)
                .sorted()
                .distinct()
                .toArray();
    }

    // Shapes.create: a box on the grid has every line of it, also above its top
    private static DoubleStream of(Box part) {
        int cuts = cuts(part.minY(), part.maxY());
        if (cuts < 0 || cuts(part.minX(), part.maxX()) < 0 || cuts(part.minZ(), part.maxZ()) < 0) {
            return DoubleStream.of(part.minY(), part.maxY());
        }
        double[] lines = new double[cuts + 1];
        Arrays.setAll(lines, line -> (double) line / cuts);
        return Arrays.stream(lines);
    }

    private static int cuts(double min, double max) {
        if (min < -PRECISION || max > 1.0 + PRECISION) {
            return -1;
        }
        for (int grid = 0; grid < GRIDS; grid++) {
            int cuts = 1 << grid;
            if (onGrid(min * cuts, cuts) && onGrid(max * cuts, cuts)) {
                return cuts;
            }
        }
        return -1;
    }

    private static boolean onGrid(double line, int cuts) {
        return Math.abs(line - Math.round(line)) < PRECISION * cuts;
    }
}
