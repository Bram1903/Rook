/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.collision;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.air.AirTravel;
import ac.rook.core.simulation.travel.air.EffectiveGravity;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

public final class Bounce {

    private static final double NON_LIVING_SCALE = 0.8F; // Entity.getBlockBounciness, SlimeBlock.bounceUp before 26.2

    private final boolean restitutesMovement;
    private final Span bounced = new Span();
    private final Span restitution = new Span();

    public Bounce(Protocol protocol) {
        this.restitutesMovement = protocol.isAtLeast(Release.V26_2);
    }

    public void apply(Tick tick, Branch branch) {
        updateRestitution(tick);
        if (branch.stuck() || Restitution.isSuppressingBounce(tick, branch) || restitution.max() <= 0.0) {
            return;
        }
        Span velocity = branch.movement().y();
        Span afterMove = branch.afterMove().y();
        if (!tick.current().onGround()) {
            includeStoppedRise(velocity, afterMove);
            return;
        }
        double minVelocity = restitutesMovement ? -EffectiveGravity.min(tick, TriState.TRUE) : 0.0;
        if (velocity.min() >= minVelocity) {
            return;
        }
        double minBounce = bounce(tick, Math.min(velocity.max(), minVelocity), false);
        double maxBounce = bounce(tick, velocity.min(), true);
        bounced.set(
                minBounce * (minBounce < 0.0 ? restitution.max() : restitution.min()),
                maxBounce * (maxBounce < 0.0 ? restitution.min() : restitution.max()));
        if (certainlyBounces(tick, velocity)) {
            afterMove.set(bounced);
        } else {
            afterMove.include(bounced);
        }
    }

    // Entity.restituteMovementAfterCollisions, getBlockBounciness
    private void updateRestitution(Tick tick) {
        Span blocks = tick.collision().ground().bounce();
        double scale = tick.mover().living() ? 1.0 : NON_LIVING_SCALE;
        restitution.set(blocks.min() * scale, blocks.max() * scale);
        if (!restitutesMovement) {
            return;
        }
        Span mover = tick.attributes().bounciness();
        restitution.set(Math.max(restitution.min(), mover.min()), Math.max(restitution.max(), mover.max()));
        TriState suppressed = tick.collision().ground().suppressesBounce();
        if (suppressed.isTrue()) {
            restitution.set(0.0);
        } else if (suppressed.isUnknown()) {
            restitution.set(0.0, restitution.max());
        }
    }

    // SlimeBlock.bounceUp, BedBlock.bounceUp before 26.2: a rise that was stopped is not set to 0
    private void includeStoppedRise(Span velocity, Span afterMove) {
        if (!restitutesMovement && velocity.max() > 0.0 && afterMove.contains(0.0)) {
            afterMove.include(Math.max(velocity.min(), 0.0)).include(velocity.max());
        }
    }

    private double bounce(Tick tick, double velocity, boolean max) {
        if (velocity >= 0.0) {
            return 0.0;
        }
        return restitutesMovement ? restituted(tick, velocity, max) : -velocity;
    }

    private static double restituted(Tick tick, double velocity, boolean max) {
        Span putBack = tick.collision().putBack().y();
        double maxStep = maxStep(tick);
        double first = restituted(tick, Math.min(tick.movedY() - putBack.min(), maxStep), velocity, max);
        double second = restituted(tick, Math.min(tick.movedY() - putBack.max(), maxStep), velocity, max);
        return max ? Math.max(first, second) : Math.min(first, second);
    }

    private static double restituted(Tick tick, double moved, double velocity, boolean max) {
        double portion = Math.min(moved / velocity, 1.0); // below 0 for a step up
        boolean upper = max == portion >= 0.0;
        double gravity = upper ? EffectiveGravity.max(tick, TriState.TRUE) : EffectiveGravity.min(tick, TriState.TRUE);
        double drag = 1.0 + portion * (AirTravel.airDrag(tick, upper) - 1.0);
        return (portion * gravity - velocity) * drag;
    }

    // Entity.collide: a fall goes up by no more than a step
    private static double maxStep(Tick tick) {
        BlockCollision collision = tick.collision();
        return tick.attributes().stepHeight().max() + collision.secondStep() + collision.riseAfterStep();
    }

    private boolean certainlyBounces(Tick tick, Span velocity) {
        double minSpeed = restitutesMovement ? EffectiveGravity.max(tick, TriState.TRUE) : 0.0;
        return restitution.min() > 0.0 && -velocity.max() > minSpeed;
    }

    public boolean fromSent(Tick tick, Area afterMove) {
        updateRestitution(tick);
        boolean suppressed = !tick.mover().vehicle() && !tick.keys().mayReleaseShift();
        boolean mayBounce = tick.current().onGround() && !suppressed && restitution.max() > 0.0;
        if (!mayBounce) {
            return true;
        }
        if (!tick.previous().onGround() || tick.knockbacks().count() > 0) {
            return false;
        }
        // a tick of gravity, which restituteMovementAfterCollisions adds once more
        double maxFall = 2.0 * tick.attributes().gravity().max();
        afterMove.y().include(maxFall * restitution.max());
        return true;
    }
}
