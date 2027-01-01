/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.collision;

import ac.rook.core.entity.Entities;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.MovedBox;
import ac.rook.core.world.collision.shape.PoseFits;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;

import java.util.function.Predicate;

public final class EntityColliders {

    private static final double INSIDE = 1.0E-7; // Entity.canFallAtLeast
    private static final double SUPPORTS = 1.0E-6; // Entity.checkSupportingBlock
    private static final double EDGE_STEP = 0.05; // Player.maybeBackOffFromEdge
    private static final Direction[] SIDES = {Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};

    private final Entities entities;
    private final Predicate<AxisAlignedBox> mayTouch;
    private final MutableBox region = MutableBox.empty();
    private final MutableBox placed = MutableBox.empty();

    public EntityColliders(Entities entities, Predicate<AxisAlignedBox> mayTouch) {
        this.entities = entities;
        this.mayTouch = mayTouch;
    }

    public void collect(MovedBox box, BlockCollision into) {
        region.set(box.bounds()).inflate(MovedBox.COLLIDER_GAP);
        if (!mayTouch.test(region)) {
            return;
        }
        if (mayTouch.test(box.above(region))) {
            into.collides(Direction.UP, into.collides(Direction.UP).or(TriState.UNKNOWN));
        }
        for (Direction side : SIDES) {
            if (mayTouch.test(box.adjacent(side, region))) {
                into.collides(side, into.collides(side).or(TriState.UNKNOWN));
            }
        }
    }

    public void collectLowerCeiling(MovedBox box, double rise, BlockCollision into) {
        double head = box.smallestNow().maxY();
        region.set(box.bounds());
        region.set(region.minX(), head, region.minZ(), region.maxX(), region.maxY() + rise, region.maxZ());
        if (mayTouch.test(region)) {
            into.lowerCeilingAhead(true);
        }
    }

    public void collectStepUp(MovedBox box, BlockCollision into) {
        if (mayTouch.test(box.steppedOver(into.riseAfterStep(), region))) {
            into.steppedUp(into.steppedUp().or(TriState.UNKNOWN));
        }
    }

    public void collectLanding(MovedBox box, double fall, BlockCollision into) {
        region.set(box.last());
        region.set(
                region.minX(),
                region.minY() - fall - INSIDE,
                region.minZ(),
                region.maxX(),
                region.minY(),
                region.maxZ());
        if (mayTouch.test(region)) {
            into.landedBeforeStep(into.landedBeforeStep().or(TriState.UNKNOWN));
        }
    }

    public void collectEdges(MovedBox box, double stepHeight, BlockCollision into) {
        double feet = box.last().minY();
        region.set(box.bounds()).inflate(EDGE_STEP, 0.0, EDGE_STEP);
        region.set(region.minX(), feet - stepHeight, region.minZ(), region.maxX(), feet, region.maxZ());
        if (!mayTouch.test(region)) {
            return;
        }
        for (Direction side : SIDES) {
            into.edge(side, into.edge(side).or(TriState.UNKNOWN));
        }
    }

    // not by what holds the player up, whose top it stands on to the point
    public boolean mayBlock(MutableBox posed) {
        double feet = posed.minY() + INSIDE + SentPosition.THRESHOLD;
        region.set(posed).deflate(INSIDE);
        region.set(region.minX(), feet, region.minZ(), region.maxX(), region.maxY(), region.maxZ());
        return mayTouch.test(region);
    }

    // the same where the server puts the player, without what a client may leave unsent
    public boolean carries(MutableBox standing) {
        return mayCarry(placed.set(standing).deflate(SentPosition.THRESHOLD, 0.0, SentPosition.THRESHOLD));
    }

    public boolean mayCarry(MutableBox standing) {
        region.set(standing).deflate(INSIDE, 0.0, INSIDE);
        region.set(
                region.minX(),
                standing.minY() - SUPPORTS,
                region.minZ(),
                region.maxX(),
                standing.minY(),
                region.maxZ());
        return mayTouch.test(region);
    }

    public void collectPoses(MutableBox standing, MutableBox crouching, MutableBox swimming, PoseFits into) {
        if (!mayBlock(standing)) {
            return;
        }
        into.standing(into.standing().and(TriState.UNKNOWN));
        if (mayBlock(crouching)) {
            into.crouching(into.crouching().and(TriState.UNKNOWN));
        }
        if (mayBlock(swimming)) {
            into.swimming(into.swimming().and(TriState.UNKNOWN));
        }
    }
}
