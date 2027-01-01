/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.collision;

import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.air.AirTravel;

// Entity.restituteMovementAfterCollisions, from 26.2
public final class Restitution {

    private static final double MIN_RISE = 0.003; // LivingEntity.aiStep stops what is slower, ahead of a jump

    public void hitWall(Tick tick, Branch branch, Span area, boolean ahead, Span afterMove) {
        Span bounciness = tick.attributes().bounciness();
        if (!mayBounce(tick, branch)) {
            afterMove.include(0.0);
            return;
        }
        double minSpeed = ahead ? Math.max(area.min(), 0.0) : Math.max(-area.max(), 0.0);
        double maxSpeed = ahead ? area.max() : -area.min();
        double away = ahead ? -1.0 : 1.0;
        afterMove.include(away * minSpeed * bounciness.min()).include(away * maxSpeed * bounciness.max());
    }

    public void hitCeiling(Tick tick, Branch branch, Span sent, Span area, Span afterMove) {
        double minRise = Math.max(Math.max(area.min(), sent.min()), Double.MIN_NORMAL);
        bounceDown(tick, branch, sent, minRise, Math.max(area.max(), minRise), 1.0, afterMove);
    }

    // a step up moves the player further than its velocity, which Entity.move takes for a hit from below. Of a portion
    // the drag leaves nothing of, no more comes back
    public void stepUp(Tick tick, Branch branch, Span sent, Span area, Span afterMove) {
        double minRise = Math.max(area.min(), MIN_RISE);
        double maxPortion = 1.0 / (1.0 - AirTravel.airDrag(tick, true));
        bounceDown(tick, branch, sent, minRise, Math.max(area.max(), minRise), maxPortion, afterMove);
    }

    private static void bounceDown(
            Tick tick, Branch branch, Span sent, double minRise, double maxRise, double limit, Span afterMove) {
        if (!mayBounce(tick, branch)) {
            afterMove.include(0.0);
            return;
        }
        double minPortion = Math.clamp(sent.min() / maxRise, 0.0, limit);
        double maxPortion = Math.clamp(sent.max() / minRise, 0.0, limit);
        double gravity = tick.attributes().gravity().max();
        double minLoss = 1.0 - AirTravel.airDrag(tick, true);
        double highest = (minRise / gravity + 1.0 / minLoss) / 2.0;
        highest = Math.min(Math.max(highest, minPortion), maxPortion);
        afterMove.include(bounced(tick, highest, minRise, true));
        afterMove.include(bounced(tick, minPortion, minRise, true));
        afterMove.include(bounced(tick, minPortion, maxRise, false));
        afterMove.include(bounced(tick, maxPortion, maxRise, false));
    }

    // what gravity pulls back for the portion of the velocity that was moved, and the drag of that portion
    private static double bounced(Tick tick, double portion, double rise, boolean up) {
        Span gravity = tick.attributes().gravity();
        Span bounciness = tick.attributes().bounciness();
        double pull = portion * (up ? gravity.max() : gravity.min()) - rise;
        boolean furthest = up == pull > 0.0;
        double drag = 1.0 + portion * (AirTravel.airDrag(tick, furthest) - 1.0);
        return pull * Math.max(drag, 0.0) * (furthest ? bounciness.max() : bounciness.min());
    }

    private static boolean mayBounce(Tick tick, Branch branch) {
        return tick.attributes().bounciness().max() > 0.0 && !isSuppressingBounce(tick, branch);
    }

    // Entity.isSuppressingBounce
    static boolean isSuppressingBounce(Tick tick, Branch branch) {
        return !tick.mover().vehicle() && branch.keys().shift();
    }
}
