/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.bounded;

import ac.rook.core.entity.interpolation.handler.InterpolationHandler;
import ac.rook.core.entity.interpolation.handler.PossibleHandlers;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.UpdateTicks;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.List;

// while the ticks of the client are unknown, only the box the entity must be in
public final class BoundedInterpolation {

    private static final long NEVER = Long.MAX_VALUE;

    private final EntityUpdates updates;
    private final UpdateTicks ticks;
    private final InterpolationHandler.Factory handlers;
    private final InterpolationHandler prototype;
    private final BoundedSteps pending;
    private final BoundedSteps received;
    private final PossiblePosition pendingBounds = new PossiblePosition();
    private final PossiblePosition targets = new PossiblePosition();
    private final PossiblePosition end = new PossiblePosition();
    private final PossiblePosition updateEnd = new PossiblePosition();
    private final PossiblePosition ignoredEnd = new PossiblePosition();
    private long endsBy;
    private boolean endKnown;
    private int updatesBeforeMove;
    private double moved;

    @Getter
    private boolean active;

    private boolean noAi;

    public BoundedInterpolation(EntityUpdates updates, UpdateTicks ticks, InterpolationHandler.Factory handlers) {
        this.updates = updates;
        this.ticks = ticks;
        this.handlers = handlers;
        this.prototype = handlers.create(targets, targets);
        this.pending = new BoundedSteps(prototype);
        this.received = new BoundedSteps(prototype);
    }

    public void start(PossibleHandlers possible, long tick) {
        if (active) {
            return;
        }
        active = true;
        endKnown = false;
        updatesBeforeMove = 0;
        moved = 0.0;
        if (possible.size() == 0) {
            endsBy = NEVER;
            targets.set(updates.bounds());
            pending.start(targets, Double.POSITIVE_INFINITY, tick);
            return;
        }
        endsBy = possible.endsBy(tick, tick, List.of());
        possible.bounds(targets);
        pending.start(updates.bounds(), possible.remainingWeight(), tick);
    }

    public void stop() {
        active = false;
    }

    public void clockUnknown() {
        pending.clockUnknown();
    }

    public void moved(double distance, PossibleHandlers possible, long tick) {
        updates.movedUpTo(distance);
        start(possible, tick);
        endKnown = false;
        moved = Math.max(moved, distance);
        targets.include(updates.bounds());
        pending.startAround(updates.boundsBeforeMove(pendingBounds), updates.bounds());
        updatesBeforeMove = updates.size();
    }

    public void setNoAi(boolean noAi) {
        this.noAi = noAi;
        prototype.setNoAi(noAi);
    }

    // the ticks before frozenUntil may have ticked no entity, so they bring no end nearer
    @Nullable
    public Resumed resume(long from, long tick, long frozenUntil) {
        PossiblePosition bounds = updates.bounds();
        long frozenTo = Math.min(frozenUntil, tick);
        if (endsBy != NEVER) {
            endsBy += Math.max(0, frozenTo - from);
        }
        for (int applied = 0; applied < updates.size(); applied++) {
            EntityUpdate update = updates.get(applied);
            long latest = ticks.latest(update);
            if (latest > tick) {
                removeApplied(applied);
                shrinkBounds(tick);
                return null;
            }
            boolean afterMove = applied >= updatesBeforeMove;
            boolean updateEndKnown = afterMove && prototype.endAfter(update, false, updateEnd, bounds);
            Resumed restarted = updateEndKnown && frozenUntil <= latest ? restart(update, latest, bounds) : null;
            if (restarted != null) {
                removeApplied(applied + 1);
                return restarted;
            }
            apply(applied, latest, updateEndKnown);
            updateEndsBy(update, Math.max(latest, frozenTo));
            endKnown = afterMove && prototype.endAfter(update, endKnown, end, bounds);
            targets.include(updateEndKnown ? updateEnd : bounds);
        }
        removeApplied(updates.size());
        if (!endKnown || endsBy > tick) {
            shrinkBounds(tick);
            return null;
        }
        InterpolationHandler ended = prototype.copy();
        ended.endAt(end);
        return resumed(ended, tick);
    }

    private void removeApplied(int applied) {
        updates.removeFirst(applied);
        updatesBeforeMove = Math.max(0, updatesBeforeMove - applied);
    }

    private void shrinkBounds(long tick) {
        pending.advanceTo(tick, nextUpdate(0), leftoverTick(0));
        if (mayShrink()) {
            updates.resetBounds(pending.bounds(pendingBounds));
            updates.movedUpTo(moved);
        }
    }

    private boolean mayShrink() {
        return updatesBeforeMove == 0 && pending.clockKnown();
    }

    // within its bounds, where it is after a tick, without the updates the client cannot have by then
    public PossiblePosition position(long tick, PossiblePosition into) {
        into.set(updates.bounds());
        if (!mayShrink()) {
            return into;
        }
        received.set(pending);
        for (int index = 0; nextUpdate(index) <= tick; index++) {
            EntityUpdate update = updates.get(index);
            if (leavesRemainder(update)) {
                return into;
            }
            if (update instanceof EntityUpdate.Rotate) {
                received.rotated();
            } else {
                prototype.endAfter(update, false, updateEnd, into);
                received.add(update, updateEnd, nextUpdate(index));
            }
        }
        return received.position(into).inflate(moved);
    }

    private long nextUpdate(int index) {
        return index < updates.size() ? ticks.earliest(updates.get(index)) : NEVER;
    }

    private long leftoverTick(int from) {
        for (int index = from; index < updates.size(); index++) {
            if (leavesRemainder(updates.get(index))) {
                return ticks.earliest(updates.get(index));
            }
        }
        return NEVER;
    }

    private boolean leavesRemainder(EntityUpdate update) {
        if (update instanceof EntityUpdate.Rotate) {
            return false;
        }
        return prototype.restartsOn(update) || !prototype.endAfter(update, false, ignoredEnd, updates.bounds());
    }

    private @Nullable Resumed restart(EntityUpdate update, long latest, PossiblePosition bounds) {
        boolean tickKnown = ticks.earliest(update) == latest;
        if (!tickKnown || !prototype.restartsOn(update) || targets.contains(updateEnd)) {
            return null;
        }
        InterpolationHandler started = handlers.create(bounds, targets);
        started.setNoAi(noAi);
        return started.interpolateTo(update) ? resumed(started, latest) : null;
    }

    private Resumed resumed(InterpolationHandler handler, long tick) {
        active = false;
        return new Resumed(handler, tick);
    }

    private void apply(int index, long latest, boolean updateEndKnown) {
        EntityUpdate update = updates.get(index);
        pending.advanceTo(latest, nextUpdate(index), leftoverTick(index));
        if (update instanceof EntityUpdate.Rotate) {
            pending.rotated();
        } else if (updateEndKnown) {
            pending.add(update, updateEnd, nextUpdate(index));
        } else {
            pending.clockUnknown();
        }
    }

    private void updateEndsBy(EntityUpdate update, long latest) {
        if (endsBy != NEVER) {
            endsBy = prototype.endsBy(endsBy, latest, List.of(update));
        }
    }

    public record Resumed(InterpolationHandler handler, long tick) {}
}
