/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.deferred;

import ac.rook.core.entity.interpolation.handler.InterpolationHandler;
import ac.rook.core.entity.interpolation.handler.PossibleHandlers;
import ac.rook.core.entity.interpolation.handler.target.AbstractInterpolationHandler;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.UpdateTicks;
import ac.rook.protocol.geometry.direction.Rotation;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.List;

// updates that come faster than they are read are stored, and only followed once the position is needed
public final class DeferredInterpolation {

    private static final double MAX_REMAINDER = 1.0E-5;

    private final EntityUpdates updates;
    private final UpdateTicks ticks;
    private final PossibleHandlers possible;
    private final PossiblePosition startBounds = new PossiblePosition();
    private final PossiblePosition end = new PossiblePosition();
    private UpdateGroup older = new UpdateGroup();
    private UpdateGroup newer = new UpdateGroup();

    @Getter
    private boolean waiting;

    @Getter
    private int handled;

    @Getter
    private long tick;

    public DeferredInterpolation(EntityUpdates updates, UpdateTicks ticks, PossibleHandlers possible) {
        this.updates = updates;
        this.ticks = ticks;
        this.possible = possible;
    }

    public void clear() {
        if (waiting) {
            waiting = false;
            handled = 0;
            older.clear();
            newer.clear();
        }
    }

    public void add(EntityUpdate update) {
        if (waiting) {
            newer.add(update);
        }
    }

    public boolean tryWait(long tick, int handled) {
        boolean weightFades = possible.any().weightAfterTick(1.0, 0) < 1.0;
        if (!weightFades) {
            return false;
        }
        this.tick = tick;
        this.handled = handled;
        if (!waiting) {
            waiting = true;
            group();
        }
        boolean endsOnRotation = possible.any().endsOnRotation() && (older.rotates() || newer.rotates());
        return older.onlyMoves()
                && newer.onlyMoves()
                && !endsOnRotation
                && !updates.bounds().widerThan(AbstractInterpolationHandler.SNAP_DISTANCE);
    }

    private void group() {
        for (int index = 0; index < updates.size(); index++) {
            older.add(updates.get(index));
        }
        older.close(handled, tick);
        for (int index = handled; index < updates.size(); index++) {
            newer.add(updates.get(index));
        }
    }

    public long dropFinished(long interpolatedUntil) {
        InterpolationHandler handler = possible.any();
        boolean hasRemainder = remainder(handler, tick - older.handledAt()) > MAX_REMAINDER;
        return hasRemainder ? interpolatedUntil : dropOlder(handler, interpolatedUntil);
    }

    private long dropOlder(InterpolationHandler handler, long interpolatedUntil) {
        long from = Math.max(interpolatedUntil, ticks.latest(updates.get(0)));
        long droppedAt = older.handledAt();
        double remainder = remainder(handler, droppedAt - from);
        double weight =
                possible.remainingWeight() * remainder + older.pathTicks() + older.size() * handler.weight(null);
        startBounds.set(older.ends());
        if (older.rotatesFirst()) {
            startBounds.include(possible.remainingGoals(end));
        }
        startBounds.includePart(possible.bounds(end), remainder);
        possible.startWithin(startBounds, lastEnd(handler), lastRotation(handler, interpolatedUntil), weight);
        updates.replaceFirst(older.size(), end.set(startBounds).include(newer.ends()));
        handled -= older.size();
        moveGroups();
        return droppedAt;
    }

    private PossiblePosition lastEnd(InterpolationHandler handler) {
        for (int index = older.size() - 1; index >= 0; index--) {
            EntityUpdate update = updates.get(index);
            if (handler.endAfter(update, false, end, startBounds)) {
                return end;
            }
            boolean sameEnd = handler.endAfter(update, true, end, startBounds);
            if (!sameEnd) {
                return end.set(startBounds);
            }
        }
        return possible.goal(end);
    }

    private @Nullable Rotation lastRotation(InterpolationHandler handler, long interpolatedUntil) {
        if (!older.hasRotation() && !handler.knowsTargetRotation()) {
            return null;
        }
        long nextHandled = Long.MIN_VALUE;
        for (int index = older.size() - 1; index >= 0; index--) {
            EntityUpdate update = updates.get(index);
            long handled = ticks.earliest(update);
            if (handler.endsBy(handled, handled, updates.list()) <= nextHandled) {
                return null;
            }
            Rotation rotation = rotation(update);
            if (rotation != null) {
                return rotation;
            }
            nextHandled = ticks.latest(update);
        }
        boolean stillMoving = handler.endsBy(interpolatedUntil, interpolatedUntil, List.of()) > nextHandled;
        return stillMoving ? handler.targetRotation() : null;
    }

    private void moveGroups() {
        UpdateGroup dropped = older;
        older = newer;
        older.close(handled, tick);
        newer = dropped;
        newer.clear();
        for (int index = handled; index < updates.size(); index++) {
            newer.add(updates.get(index));
        }
    }

    private static double remainder(InterpolationHandler handler, long ticks) {
        return Math.pow(handler.weightAfterTick(1.0, 0), ticks);
    }

    private static @Nullable Rotation rotation(EntityUpdate update) {
        return switch (update) {
            case EntityUpdate.Move move -> move.rotation();
            case EntityUpdate.SteppedMove move -> move.rotation();
            case EntityUpdate.Rotate rotate -> rotate.rotation();
            case EntityUpdate.Sync sync -> sync.rotation();
            default -> null;
        };
    }
}
