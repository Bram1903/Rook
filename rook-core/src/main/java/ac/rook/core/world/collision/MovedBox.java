/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision;

import ac.rook.core.math.Area;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;
import lombok.Getter;
import lombok.Setter;

@Getter
public final class MovedBox {

    public static final double COLLIDER_GAP = 3.2E-4; // Entity.move moves past a squared length of 1.0E-7

    private static final double INSIDE = 1.0E-7; // Entity.canFallAtLeast

    private final MutableBox last = MutableBox.empty();
    private final MutableBox now = MutableBox.empty();
    private final MutableBox smallestLast = MutableBox.empty();
    private final MutableBox smallestNow = MutableBox.empty();
    private final MutableBox bounds = MutableBox.empty();
    private final Area putBack = new Area().set(0.0, 0.0, 0.0);

    @Getter
    private boolean mayStartElsewhere;

    @Getter
    @Setter
    private double error = SentPosition.THRESHOLD; // how far the client may be from where now has it

    @Setter
    private double maxHeight = Double.POSITIVE_INFINITY;

    @Getter
    @Setter
    private double unsentReach;

    // where the player got off is only known within the seats it may have had
    public void startWithin(Area seat) {
        last.expand(seat);
        smallestLast.shrink(seat);
    }

    // a client that is put back before it moves is no longer certainly in what it was in
    public void mayBePutBack(Displacement displacement) {
        putBack.x().set(displacement.x());
        putBack.y().set(displacement.y());
        putBack.z().set(displacement.z());
        mayStartElsewhere = !displacement.isZero();
        smallestLast.shrink(putBack);
    }

    public MutableBox includePutBack(MutableBox start) {
        return start.expand(putBack);
    }

    public MutableBox bounds() {
        bounds.set(last);
        return (mayStartElsewhere ? includePutBack(bounds) : bounds).minmax(now);
    }

    public MutableBox steppedOver(double riseAfter, MutableBox into) {
        double feet = now.minY();
        into.set(bounds()).deflate(INSIDE - unsentReach, 0.0, INSIDE - unsentReach);
        return into.set(into.minX(), feet - riseAfter - INSIDE, into.minZ(), into.maxX(), feet, into.maxZ());
    }

    public MutableBox above(MutableBox into) {
        into.set(bounds()).deflate(INSIDE, 0.0, INSIDE);
        double top = now.maxY() - aboveHead() + COLLIDER_GAP;
        return into.set(into.minX(), smallestNow.maxY(), into.minZ(), into.maxX(), top, into.maxZ());
    }

    public MutableBox adjacent(Direction side, MutableBox into) {
        into.set(bounds()).deflate(INSIDE, 0.0, INSIDE);
        double bottom = now.minY() + INSIDE;
        double top = now.maxY() - aboveHead() - INSIDE;
        double nearest = face(side, smallestNow);
        double farthest = face(side, now) + (side.stepX() + side.stepZ()) * COLLIDER_GAP;
        double from = Math.min(nearest, farthest);
        double to = Math.max(nearest, farthest);
        return side.axis() == Axis.X
                ? into.set(from, bottom, into.minZ(), to, top, into.maxZ())
                : into.set(into.minX(), bottom, from, into.maxX(), top, to);
    }

    public double aboveHead() {
        return Math.max(0.0, now.maxY() - now.minY() - maxHeight);
    }

    public double nearestFace(Direction side) {
        return face(side, smallestNow);
    }

    private static double face(Direction side, MutableBox box) {
        if (side.axis() == Axis.X) {
            return side.stepX() > 0 ? box.maxX() : box.minX();
        }
        return side.stepZ() > 0 ? box.maxZ() : box.minZ();
    }
}
