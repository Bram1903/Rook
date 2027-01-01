/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.shape;

import ac.rook.core.math.MutableBox;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.MovedBox;
import ac.rook.core.world.collision.RiseStop;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;
import lombok.RequiredArgsConstructor;

import java.util.function.Predicate;

@RequiredArgsConstructor
public final class RiseQuery {

    private static final double INSIDE = 1.0E-7; // Entity.canFallAtLeast
    private static final int CEILING_HALVINGS = 10; // to a thousandth of the rise
    private static final Direction[] HORIZONTAL = {Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};

    private final ColliderQuery colliders;
    private final Predicate<MutableBox> mayTouchEntity;
    private final MutableBox start = MutableBox.empty();
    private final MutableBox common = MutableBox.empty();
    private final MutableBox risen = MutableBox.empty();
    private final MutableBox region = MutableBox.empty();

    public void collect(MovedBox box, double movedX, double movedZ, double rise, BlockCollision into) {
        double longest = Math.hypot(movedX, movedZ); // a rise that gets further than this is not taken back
        if (rise <= 0.0 || longest == 0.0) {
            return;
        }
        boolean found = false;
        for (Direction over : HORIZONTAL) {
            double ahead = movedX * over.stepX() + movedZ * over.stepZ();
            if (ahead < -INSIDE || !into.collides(over).canBeTrue()) {
                continue;
            }
            if (!found) {
                findRisen(box, rise);
                found = true;
            }
            boolean alongX = over.axis() == Axis.X;
            RiseStop stop = alongX ? into.riseStopOverX() : into.riseStopOverZ();
            if (mayClear(over, ahead) && stopsBeside(over, longest, alongX ? 0.0 : movedX, alongX ? movedZ : 0.0)) {
                stop.include(mayCollide(along(risen, over, longest)));
            }
        }
    }

    // up to a ceiling, which is nearer to the taller of the poses it may have
    private void findRisen(MovedBox box, double rise) {
        start.set(box.last()).deflate(INSIDE, INSIDE, INSIDE);
        double feet = start.minY();
        double tallest = start.maxY();
        double lowest = tallest - box.aboveHead();
        double highestRise = freeAbove(lowest, rise, true);
        double least = freeAbove(tallest, rise, false);
        double top = Math.max(lowest + highestRise, tallest + freeAbove(tallest, rise, true));
        within(common, feet + highestRise, Math.max(feet + highestRise, lowest + least));
        within(risen, feet + least, top);
    }

    private void within(MutableBox into, double minY, double maxY) {
        into.set(start.minX(), minY, start.minZ(), start.maxX(), maxY, start.maxZ());
    }

    private double freeAbove(double head, double rise, boolean certainly) {
        if (!stops(head, rise, certainly)) {
            return rise;
        }
        double free = 0.0;
        double stopped = rise;
        for (int half = 0; half < CEILING_HALVINGS; half++) {
            double middle = (free + stopped) / 2.0;
            if (stops(head, middle, certainly)) {
                stopped = middle;
            } else {
                free = middle;
            }
        }
        return free;
    }

    private boolean stops(double head, double rise, boolean certainly) {
        within(region, head, head + rise);
        return certainly ? colliders.collides(region).isTrue() : mayCollide(region);
    }

    private boolean mayClear(Direction over, double ahead) {
        double past = Math.max(ahead, 0.0) + MovedBox.COLLIDER_GAP;
        return !colliders.collides(along(common, over, past)).isTrue();
    }

    private boolean stopsBeside(Direction over, double longest, double sideX, double sideZ) {
        along(risen, over, longest);
        region.set(
                sideX > 0.0 ? risen.maxX() : region.minX(),
                region.minY(),
                sideZ > 0.0 ? risen.maxZ() : region.minZ(),
                sideX < 0.0 ? risen.minX() : region.maxX(),
                region.maxY(),
                sideZ < 0.0 ? risen.minZ() : region.maxZ());
        return (sideX != 0.0 || sideZ != 0.0) && mayCollide(region.expandTowards(sideX, 0.0, sideZ));
    }

    private MutableBox along(MutableBox box, Direction over, double reach) {
        return region.set(box).expandTowards(over.stepX() * reach, 0.0, over.stepZ() * reach);
    }

    private boolean mayCollide(MutableBox box) {
        return colliders.collides(box).canBeTrue() || mayTouchEntity.test(box);
    }
}
