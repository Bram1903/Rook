/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback;

import ac.rook.core.simulation.tick.position.Location;
import ac.rook.protocol.geometry.vector.Vector3d;

// motion is what the player leaves it with. One that lands ends the fall, and the server deals the damage
public record SetbackPosition(Vector3d position, double dropped, double fallen, Vector3d motion, boolean lands) {

    public SetbackPosition(Vector3d position, double dropped, double fallen) {
        this(position, dropped, fallen, Vector3d.ZERO, false);
    }

    SetbackPosition movedTo(Vector3d position) {
        return new SetbackPosition(position, dropped, fallen, motion, lands);
    }

    public SetbackPosition withMotion(Vector3d motion) {
        return new SetbackPosition(position, dropped, fallen, motion, lands);
    }

    public SetbackPosition landing() {
        return new SetbackPosition(position, dropped, fallen, motion, true);
    }

    public double fallenAfter() {
        return lands ? 0.0 : fallen;
    }

    public double fallenFrom(Vector3d from, double fallDistance) {
        if (from.equals(position)) {
            return fallDistance;
        }
        return Math.max(fallDistance + Math.min(from.y() - position.y(), dropped), fallen);
    }

    public static SetbackPosition of(Location at, double dropped) {
        return of(at, dropped, 0.0);
    }

    public static SetbackPosition of(Vector3d position, double dropped) {
        return new SetbackPosition(position, dropped, 0.0);
    }

    public static SetbackPosition of(Location at, double dropped, double fallen) {
        return new SetbackPosition(Vector3d.of(at.x(), at.y(), at.z()), dropped, fallen);
    }
}
