/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.position;

import ac.rook.core.simulation.tick.position.ClientPlacements;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.protocol.geometry.vector.Vector3d;
import lombok.Getter;

@Getter
public final class AcceptedPosition {

    private static final int CANCELLED = Integer.MAX_VALUE;

    private final Location at = new Location();
    private double fallen;
    private Vector3d motion = Vector3d.ZERO;
    private int pendingPlacement = ClientPlacements.NONE;

    public void set(Location at, double fallen, Vector3d motion, int placement) {
        this.at.set(at);
        this.fallen = fallen;
        this.motion = motion;
        this.pendingPlacement = placement;
    }

    public void set(AcceptedPosition other) {
        set(other.at, other.fallen, other.motion, other.pendingPlacement);
    }

    public boolean pending() {
        return pendingPlacement != ClientPlacements.NONE;
    }

    void placementsEnded(int upTo) {
        if (pendingPlacement <= upTo) {
            pendingPlacement = ClientPlacements.NONE;
        }
    }

    void placementCancelled() {
        if (pending()) {
            pendingPlacement = CANCELLED;
        }
    }
}
