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
import ac.rook.core.simulation.collision.axis.HorizontalAxis;
import ac.rook.core.simulation.collision.axis.VerticalAxis;
import ac.rook.core.simulation.collision.sent.EdgeVelocity;
import ac.rook.core.simulation.collision.sent.SentMovement;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.protocol.geometry.direction.Direction;

public final class MoveCollision {

    private final FallDistance fallDistance;
    private final StuckSpeed stuckSpeed = new StuckSpeed();
    private final Area stuck = new Area();
    private final SentMovement sent = new SentMovement();
    private final Restitution restitution = new Restitution();
    private final HorizontalAxis horizontal = new HorizontalAxis(restitution);
    private final VerticalAxis vertical = new VerticalAxis(restitution);

    public MoveCollision(FallDistance fallDistance) {
        this.fallDistance = fallDistance;
    }

    public void resolve(Tick tick, Branch branch) {
        Area movement = branch.stuck() ? stuckSpeed.apply(tick, branch.movement(), stuck) : branch.movement();
        Area afterMove = branch.afterMove();
        boolean mayBackOff = branch.keys().shift()
                && !branch.flying()
                && movement.y().min() <= 0.0
                && fallDistance.aboveGround(tick)
                && nearEdge(tick);
        sent.update(tick, branch);
        horizontal.start(tick, branch, mayBackOff);
        double offsetX = horizontal.resolve(sent.x(), movement.x(), Direction.EAST, Direction.WEST, afterMove.x());
        double offsetZ = horizontal.resolve(sent.z(), movement.z(), Direction.SOUTH, Direction.NORTH, afterMove.z());
        double offsetY = vertical.resolve(tick, branch, sent.y(), movement);
        branch.offset(Math.sqrt(offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ));
        branch.stoppedSideways(horizontal.stopped());
        if (branch.stuck()) {
            afterMove.set(0.0, 0.0, 0.0);
        }
    }

    private static boolean nearEdge(Tick tick) {
        BlockCollision collision = tick.collision();
        return collision.edge(Direction.EAST).canBeTrue()
                || collision.edge(Direction.WEST).canBeTrue()
                || collision.edge(Direction.SOUTH).canBeTrue()
                || collision.edge(Direction.NORTH).canBeTrue();
    }

    public boolean fromSent(Tick tick, Area afterMove) {
        BlockCollision collision = tick.collision();
        if (tick.stuck().isTrue()) {
            afterMove.set(0.0, 0.0, 0.0);
            return true;
        }
        boolean certain = applySent(tick, collision, afterMove);
        if (tick.keys().mayHoldShift() && fallDistance.aboveGround(tick) && nearEdge(tick)) {
            EdgeVelocity.widen(afterMove);
        }
        if (tick.stuck().canBeTrue()) {
            afterMove.x().include(0.0);
            afterMove.y().include(0.0);
            afterMove.z().include(0.0);
        }
        return certain;
    }

    private boolean applySent(Tick tick, BlockCollision collision, Area afterMove) {
        sent.update(tick);
        boolean certain = applyAxis(
                        tick,
                        sent.x(),
                        wallToward(tick, Direction.EAST),
                        wallToward(tick, Direction.WEST),
                        afterMove.x())
                && applyAxis(
                        tick,
                        sent.z(),
                        wallToward(tick, Direction.SOUTH),
                        wallToward(tick, Direction.NORTH),
                        afterMove.z());
        if (tick.current().onGround()) {
            afterMove.y().set(0.0);
            return certain;
        }
        certain &= applyAxis(tick, sent.y(), collision.collides(Direction.UP), TriState.FALSE, afterMove.y());
        if (collision.steppedUp().canBeTrue()) {
            afterMove.y().include(0.0); // Entity.move, a rise that ends on a step is stopped
        }
        return certain;
    }

    private static TriState wallToward(Tick tick, Direction direction) {
        return tick.hitNoWall() ? TriState.FALSE : tick.collision().collides(direction);
    }

    private static boolean applyAxis(
            Tick tick, Span sent, TriState positiveWall, TriState negativeWall, Span afterMove) {
        afterMove.set(sent);
        boolean mayStopPositive = sent.max() >= 0.0 && positiveWall.canBeTrue();
        boolean mayStopNegative = sent.min() <= 0.0 && negativeWall.canBeTrue();
        if (mayStopPositive || mayStopNegative) {
            afterMove.include(0.0);
            return tick.attributes().bounciness().max() <= 0.0;
        }
        return true;
    }
}
