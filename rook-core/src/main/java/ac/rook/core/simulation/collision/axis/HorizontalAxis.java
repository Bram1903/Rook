/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.collision.axis;

import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.collision.Restitution;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.protocol.geometry.direction.Direction;
import lombok.Getter;

public final class HorizontalAxis extends CollisionAxis {

    private final Restitution restitution;
    private Tick tick = new Tick();
    private Branch branch = new Branch();
    private boolean mayBackOff;

    @Getter
    private TriState stopped = TriState.FALSE;

    public HorizontalAxis(Restitution restitution) {
        this.restitution = restitution;
    }

    public void start(Tick tick, Branch branch, boolean mayBackOff) {
        this.tick = tick;
        this.branch = branch;
        this.mayBackOff = mayBackOff;
        this.stopped = TriState.FALSE;
    }

    public double resolve(Span sent, Span area, Direction positive, Direction negative, Span afterMove) {
        BlockCollision collision = tick.collision();
        TriState positiveWall = collision.collides(positive);
        TriState negativeWall = collision.collides(negative);
        double moveOffset = sent.distanceTo(area.min(), area.max());
        double wallOffset = collisionOffset(sent, area, positiveWall, negativeWall);
        double edgeOffset = mayBackOff
                ? collisionOffset(sent, area, collision.edge(positive), collision.edge(negative))
                : IMPOSSIBLE;
        double nearest = Math.min(moveOffset, Math.min(wallOffset, edgeOffset));
        afterMove.clear();
        boolean movedFully = fits(moveOffset, nearest);
        boolean backedOff = fits(edgeOffset, nearest);
        if (movedFully) {
            includeFreeMovement(tick, sent, area, afterMove);
        }
        if (fits(wallOffset, nearest) && !(movedFully && tick.hitNoWall())) {
            includeStop(area, positiveWall, negativeWall, afterMove);
            stopped = stopped.or(movedFully || backedOff ? TriState.UNKNOWN : TriState.TRUE);
        }
        if (backedOff) {
            afterMove.include(area);
        }
        return nearest;
    }

    private void includeStop(Span area, TriState positiveWall, TriState negativeWall, Span afterMove) {
        if (area.max() > 0.0 && positiveWall.canBeTrue()) {
            restitution.hitWall(tick, branch, area, true, afterMove);
        }
        if (area.min() < 0.0 && negativeWall.canBeTrue()) {
            restitution.hitWall(tick, branch, area, false, afterMove);
        }
    }
}
