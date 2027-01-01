/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.update;

import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.entity.movement.MinecartStep;
import ac.rook.protocol.world.entity.movement.Relative;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

public sealed interface EntityUpdate {

    int ping();

    int tick();

    default @Nullable SteppedPath path() {
        return null;
    }

    default int pathTicks() {
        SteppedPath path = path();
        return path != null ? path.totalTicks() : 0;
    }

    record Move(double x, double y, double z, @Nullable Rotation rotation, int ping, int tick) implements EntityUpdate {

        public PossiblePosition end(PossiblePosition into) {
            return into.set(x, y, z);
        }
    }

    record SteppedMove(SteppedPath path, @Nullable Rotation rotation, int ping, int tick) implements EntityUpdate {

        public PossiblePosition end(PossiblePosition into) {
            return into.set(path.endX(), path.endY(), path.endZ());
        }
    }

    record Rotate(Rotation rotation, int ping, int tick) implements EntityUpdate {}

    sealed interface OfFlight extends EntityUpdate {}

    record Motion(double x, double y, double z, boolean added, int ping, int tick) implements OfFlight {}

    record Power(double acceleration, int ping, int tick) implements OfFlight {}

    record Sync(double x, double y, double z, @Nullable SteppedPath path, Rotation rotation, int ping, int tick)
            implements EntityUpdate {

        public PossiblePosition end(PossiblePosition into) {
            return into.set(x, y, z);
        }
    }

    record SetPos(Box destination, boolean mayStay, int ping, int tick) implements EntityUpdate {

        public PossiblePosition destination(PossiblePosition position, PossiblePosition into) {
            if (mayStay) {
                into.set(position);
            } else {
                into.set(destination.minX(), destination.minY(), destination.minZ());
            }
            return into.include(destination.minX(), destination.minY(), destination.minZ())
                    .include(destination.maxX(), destination.maxY(), destination.maxZ());
        }
    }

    record Teleport(double x, double y, double z, Set<Relative> relatives, Rotation rotation, int ping, int tick)
            implements EntityUpdate {

        public boolean relativeX() {
            return relatives.contains(Relative.X);
        }

        public boolean relativeY() {
            return relatives.contains(Relative.Y);
        }

        public boolean relativeZ() {
            return relatives.contains(Relative.Z);
        }

        public boolean relativePosition() {
            return relativeX() || relativeY() || relativeZ();
        }

        public boolean relativeRotation() {
            return relatives.contains(Relative.YAW) || relatives.contains(Relative.PITCH);
        }

        public PossiblePosition destination(PossiblePosition base, PossiblePosition into) {
            return into.set(
                    (relativeX() ? base.minX() : 0.0) + x,
                    (relativeY() ? base.minY() : 0.0) + y,
                    (relativeZ() ? base.minZ() : 0.0) + z,
                    (relativeX() ? base.maxX() : 0.0) + x,
                    (relativeY() ? base.maxY() : 0.0) + y,
                    (relativeZ() ? base.maxZ() : 0.0) + z);
        }
    }

    record MinecartSteps(double[] positions, float[] weights, float[] yaws, int ping, int tick)
            implements EntityUpdate {

        public static final double PARTIAL_TICK_ROUNDING = 1.0E-4; // NewMinecartBehavior.getCurrentLerpStep

        public static MinecartSteps of(List<MinecartStep> steps, int ping, int tick) {
            double[] positions = new double[steps.size() * 3];
            float[] weights = new float[steps.size()];
            float[] yaws = new float[steps.size()];
            for (int step = 0; step < steps.size(); step++) {
                MinecartStep each = steps.get(step);
                positions[step * 3] = each.position().x();
                positions[step * 3 + 1] = each.position().y();
                positions[step * 3 + 2] = each.position().z();
                weights[step] = each.weight();
                yaws[step] = each.rotation().yaw();
            }
            return new MinecartSteps(positions, weights, yaws, ping, tick);
        }

        public int size() {
            return weights.length;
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

        public float weight(int step) {
            return weights[step];
        }

        public float yaw(int step) {
            return yaws[step];
        }

        public boolean end(PossiblePosition into) {
            int lastWeighed = size() - 1;
            while (lastWeighed >= 0 && weight(lastWeighed) <= 0.0F) {
                lastWeighed--;
            }
            if (lastWeighed < 0) {
                return false;
            }
            into.set(x(lastWeighed), y(lastWeighed), z(lastWeighed));
            for (int step = lastWeighed + 1; step < size(); step++) {
                into.include(x(step), y(step), z(step));
            }
            into.inflate(PARTIAL_TICK_ROUNDING);
            return true;
        }
    }
}
