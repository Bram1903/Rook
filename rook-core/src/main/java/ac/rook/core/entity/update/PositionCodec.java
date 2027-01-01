/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.update;

import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.DeltaStep;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class PositionCodec {

    private static final double TRUNCATION_STEPS = 4096.0; // VecDeltaCodec.TRUNCATION_STEPS

    private double baseX;
    private double baseY;
    private double baseZ;

    public void setBase(double x, double y, double z) {
        baseX = x;
        baseY = y;
        baseZ = z;
    }

    public boolean isBase(PossiblePosition position) {
        return position.sameAs(new PossiblePosition(baseX, baseY, baseZ));
    }

    public EntityUpdate.Move move(
            double deltaX, double deltaY, double deltaZ, @Nullable Rotation rotation, int ping, int tick) {
        baseX = decode(baseX, deltaX);
        baseY = decode(baseY, deltaY);
        baseZ = decode(baseZ, deltaZ);
        return new EntityUpdate.Move(baseX, baseY, baseZ, rotation, ping, tick);
    }

    public EntityUpdate.SteppedMove move(
            List<DeltaStep> steps, boolean startImmediately, @Nullable Rotation rotation, int ping, int tick) {
        double[] positions = new double[steps.size() * 3];
        int[] ticks = new int[steps.size()];
        for (int step = 0; step < ticks.length; step++) {
            Vector3d delta = steps.get(step).delta();
            baseX = decode(baseX, delta.x());
            baseY = decode(baseY, delta.y());
            baseZ = decode(baseZ, delta.z());
            positions[step * 3] = baseX;
            positions[step * 3 + 1] = baseY;
            positions[step * 3 + 2] = baseZ;
            ticks[step] = steps.get(step).ticks();
        }
        return new EntityUpdate.SteppedMove(new SteppedPath(positions, ticks, startImmediately), rotation, ping, tick);
    }

    private static double decode(double base, double delta) {
        long steps = Math.round(delta * TRUNCATION_STEPS);
        if (steps == 0L) {
            return base;
        }
        return (Math.round(base * TRUNCATION_STEPS) + steps) / TRUNCATION_STEPS;
    }
}
