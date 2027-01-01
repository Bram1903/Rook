/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.flight;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.protocol.geometry.vector.Vector3d;

import java.util.ArrayList;
import java.util.List;

// TODO remove this workaround and CulledTarget once few players have EntityCulling before 1.12.0, which fixed it
// Those versions leave out the ticks of a wind charge out of view, so it may still be anywhere it flew through
// since the server last placed it
public final class CulledPath {

    public static final CulledPath NONE = new CulledPath(List.of());

    private static final int MAX_TICKS = 10; // EntityType.WIND_CHARGE, its update interval

    private final List<Vector3d> steps;

    CulledPath() {
        this(new ArrayList<>(0));
    }

    private CulledPath(List<Vector3d> steps) {
        this.steps = steps;
    }

    void flown(double x, double y, double z) {
        steps.add(Vector3d.of(x, y, z));
        if (steps.size() > MAX_TICKS) {
            steps.removeFirst();
        }
    }

    void placed() {
        steps.clear();
    }

    void include(CulledPath other) {
        if (other.ticks() > ticks()) {
            steps.clear();
            steps.addAll(other.steps);
        }
    }

    public CulledPath copy() {
        return new CulledPath(new ArrayList<>(steps));
    }

    public int ticks() {
        return steps.size();
    }

    public void move(PossiblePosition at, int culled, int to) {
        int direction = to > culled ? -1 : 1;
        for (int index = Math.min(culled, to); index < Math.max(culled, to); index++) {
            Vector3d step = steps.get(steps.size() - 1 - index);
            at.move(step.x() * direction, step.y() * direction, step.z() * direction);
        }
    }
}
