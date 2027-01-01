/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.collision.axis;

import ac.rook.core.math.Span;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.result.offset.Offsets;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

abstract class CollisionAxis {

    static final double IMPOSSIBLE = Double.POSITIVE_INFINITY;

    final double collisionOffset(Span sent, Span area, TriState positiveWall, TriState negativeWall) {
        double nearest = IMPOSSIBLE;
        if (area.max() > 0.0 && positiveWall.canBeTrue()) {
            nearest = sent.distanceTo(0.0, area.max());
        }
        if (area.min() < 0.0 && negativeWall.canBeTrue()) {
            nearest = Math.min(nearest, sent.distanceTo(area.min(), 0.0));
        }
        return nearest;
    }

    final void includeFreeMovement(Tick tick, Span sent, Span area, Span afterMove) {
        if (sent.distanceTo(area.min(), area.max()) > Offsets.TOLERANCE) {
            // no motion a player can have, so it goes on with the nearest that it can
            afterMove.include(sent.min() > area.max() ? area.max() : area.min());
            return;
        }
        double threshold = tick.positionSent() ? 0.0 : SentPosition.THRESHOLD;
        afterMove.include(Math.clamp(area.min(), sent.min() - threshold, sent.max() + threshold));
        afterMove.include(Math.clamp(area.max(), sent.min() - threshold, sent.max() + threshold));
    }

    final boolean fits(double offset, double nearest) {
        return offset <= Offsets.TOLERANCE || offset == nearest;
    }
}
