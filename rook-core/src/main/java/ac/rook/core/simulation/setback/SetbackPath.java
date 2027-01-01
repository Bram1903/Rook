/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback;

import ac.rook.protocol.geometry.vector.Vector3d;

import java.util.List;
import java.util.function.UnaryOperator;

public record SetbackPath(Vector3d from, List<SetbackPosition> positions) {

    public static final SetbackPath NONE = new SetbackPath(Vector3d.of(0.0, 0.0, 0.0), List.of());

    public SetbackPath {
        positions = List.copyOf(positions);
    }

    public boolean isEmpty() {
        return positions.isEmpty();
    }

    public boolean hasMotion() {
        return !isEmpty() && !positions.getLast().motion().equals(Vector3d.ZERO);
    }

    public Vector3d end() {
        return isEmpty() ? from : positions.getLast().position();
    }

    public SetbackPath moved(UnaryOperator<Vector3d> change) {
        return new SetbackPath(
                from,
                positions.stream()
                        .map(position -> position.movedTo(change.apply(position.position())))
                        .toList());
    }

    public SetbackPath toEnd() {
        if (positions.size() <= 1) {
            return this;
        }
        double fallen = 0.0;
        double height = from.y();
        for (SetbackPosition position : positions) {
            fallen = position.position().y() > height ? 0.0 : fallen + position.dropped();
            height = position.position().y();
        }
        SetbackPosition last = positions.getLast();
        SetbackPosition end = new SetbackPosition(
                last.position(), fallen, Math.max(last.fallen(), fallen), last.motion(), last.lands());
        return new SetbackPath(from, List.of(end));
    }

    public double startDistance() {
        return isEmpty() ? 0 : distance(from, positions.getFirst().position());
    }

    public double endDistance() {
        return distance(from, end());
    }

    public double dropped() {
        return positions.stream().mapToDouble(SetbackPosition::dropped).sum();
    }

    private static double distance(Vector3d from, Vector3d to) {
        double x = to.x() - from.x();
        double y = to.y() - from.y();
        double z = to.z() - from.z();
        return Math.sqrt(x * x + y * y + z * z);
    }
}
