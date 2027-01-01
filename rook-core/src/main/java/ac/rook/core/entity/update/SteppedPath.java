/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.update;

import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.PositionStep;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class SteppedPath {

    private final double[] positions;
    private final int[] ticks;

    @Getter
    private final boolean startImmediately;

    public SteppedPath(double[] positions, int[] ticks, boolean startImmediately) {
        this.positions = positions;
        this.ticks = ticks;
        this.startImmediately = startImmediately;
    }

    public static @Nullable SteppedPath of(List<PositionStep> steps, boolean startImmediately) {
        if (steps.isEmpty()) {
            return null;
        }
        double[] positions = new double[steps.size() * 3];
        int[] ticks = new int[steps.size()];
        for (int step = 0; step < ticks.length; step++) {
            Vector3d position = steps.get(step).position();
            positions[step * 3] = position.x();
            positions[step * 3 + 1] = position.y();
            positions[step * 3 + 2] = position.z();
            ticks[step] = steps.get(step).tickOffset();
        }
        return new SteppedPath(positions, ticks, startImmediately);
    }

    public int size() {
        return ticks.length;
    }

    public double x(int step) {
        return positions[step * 3];
    }

    public double y(int step) {
        return positions[step * 3 + 1];
    }

    public double z(int step) {
        return positions[step * 3 + 2];
    }

    public int ticks(int step) {
        return ticks[step];
    }

    public int totalTicks() {
        int total = 0;
        for (int tick : ticks) {
            total += tick;
        }
        return total;
    }

    public void includeInto(PossiblePosition box) {
        for (int step = 0; step < size(); step++) {
            box.include(x(step), y(step), z(step));
        }
    }

    public double endX() {
        return x(size() - 1);
    }

    public double endY() {
        return y(size() - 1);
    }

    public double endZ() {
        return z(size() - 1);
    }
}
