/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.collision.axis;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.collision.Restitution;
import ac.rook.core.simulation.result.offset.Offsets;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.protocol.geometry.direction.Direction;

public final class VerticalAxis extends CollisionAxis {

    private final Restitution restitution;

    public VerticalAxis(Restitution restitution) {
        this.restitution = restitution;
    }

    public double resolve(Tick tick, Branch branch, Span sent, Area movement) {
        Span afterMove = branch.afterMove().y();
        if (!tick.current().onGround()) {
            return resolveInAir(tick, branch, sent, movement);
        }
        double landed = landedOffset(tick, branch, sent, movement);
        double moved = tick.putOnLava() ? resolveInAir(tick, branch, sent, movement) : IMPOSSIBLE;
        double nearest = Math.min(landed, moved);
        if (!fits(moved, nearest)) {
            afterMove.set(0.0);
        } else if (fits(landed, nearest)) {
            afterMove.include(0.0);
        }
        return nearest;
    }

    private static double landedOffset(Tick tick, Branch branch, Span sent, Area movement) {
        Span area = movement.y();
        // a shell or a piston overhead stops a jump and pushes it back to the ground
        boolean pushedBack = branch.pushedAfterTravel()
                && tick.collision().collides(Direction.UP).canBeTrue();
        if (area.min() > 0.0 && !pushedBack) {
            return sent.distanceTo(area.min(), area.max());
        }
        double moveOffset = sent.distanceTo(Math.min(0.0, area.min()), Math.max(0.0, area.max()));
        double maxStep = tick.attributes().stepHeight().max() + tick.collision().secondStep();
        return steppedFalling(tick, movement) ? Math.min(moveOffset, sent.distanceTo(0.0, maxStep)) : moveOffset;
    }

    private double resolveInAir(Tick tick, Branch branch, Span sent, Area movement) {
        Span area = movement.y();
        Span afterMove = branch.afterMove().y();
        double maxStep = tick.attributes().stepHeight().max();
        BlockCollision collision = tick.collision();
        double moveOffset = sent.distanceTo(area.min(), area.max());
        double ceilingOffset = collisionOffset(sent, area, collision.collides(Direction.UP), TriState.FALSE);
        double stepOffset = stepOffset(tick, branch, sent, movement, maxStep);
        boolean landedPushed = branch.pushedAfterTravel()
                && area.min() < 0.0
                && collision.landedBeforePush().canBeTrue();
        double landOffset = landedPushed ? sent.distanceTo(area.min(), 0.0) : IMPOSSIBLE;
        double floorOffset = Math.min(stepOffset, landOffset);
        double nearest = Math.min(moveOffset, Math.min(ceilingOffset, floorOffset));
        afterMove.clear();
        if (fits(moveOffset, nearest)) {
            includeFreeMovement(tick, sent, area, afterMove);
        }
        if (fits(floorOffset, nearest)) {
            afterMove.include(0.0).include(collision.riseAfterStep());
            if (area.max() > 0.0) {
                restitution.stepUp(tick, branch, sent, area, afterMove);
            }
        }
        if (fits(ceilingOffset, nearest)) {
            restitution.hitCeiling(tick, branch, sent, area, afterMove);
        }
        return nearest;
    }

    // Entity.collide: a step up needs something to step on to, and the ground before the move or at the end of its fall
    private static boolean steppedFalling(Tick tick, Area movement) {
        BlockCollision collision = tick.collision();
        boolean fromGround =
                tick.previous().onGround() || collision.landedBeforeStep().canBeTrue();
        return fromGround && collision.steppedUp().canBeTrue();
    }

    // Entity.collide steps up to the top of a collider. A jump into a lower ceiling ahead steps back to the ground
    private static double stepOffset(Tick tick, Branch branch, Span sent, Area movement, double maxStep) {
        BlockCollision collision = tick.collision();
        double rise = movement.y().max();
        if (!branch.onGround() || rise < 0.0) {
            return IMPOSSIBLE;
        }
        if (collision.steppedUp().canBeTrue()) {
            return sent.distanceTo(0.0, maxStep + collision.secondStep() + collision.riseAfterStep());
        }
        boolean staysLevel = mayHitCeiling(movement, collision) || risesShorter(tick, movement);
        return rise > 0.0 && staysLevel ? sent.distanceTo(0.0, 0.0) : IMPOSSIBLE;
    }

    // a lower ceiling ahead is a wall to who rose beside it. A rise above what was searched may have met one
    private static boolean mayHitCeiling(Area movement, BlockCollision collision) {
        boolean searched = movement.y().max() <= collision.ceilingSearch() + Offsets.TOLERANCE;
        return collision.lowerCeilingAhead() || !searched && hitsWall(movement, collision);
    }

    private static boolean risesShorter(Tick tick, Area movement) {
        BlockCollision collision = tick.collision();
        double moved = Math.hypot(tick.movedX(), tick.movedZ());
        return collision.riseStopOverX().mayBeShorter(movement, moved)
                || collision.riseStopOverZ().mayBeShorter(movement, moved);
    }

    private static boolean hitsWall(Area movement, BlockCollision collision) {
        return mayStop(movement.x(), collision.collides(Direction.EAST), collision.collides(Direction.WEST))
                || mayStop(movement.z(), collision.collides(Direction.SOUTH), collision.collides(Direction.NORTH));
    }

    private static boolean mayStop(Span area, TriState ahead, TriState behind) {
        return area.max() > 0.0 && ahead.canBeTrue() || area.min() < 0.0 && behind.canBeTrue();
    }
}
