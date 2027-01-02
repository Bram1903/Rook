/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation;

import ac.rook.core.entity.interpolation.bounded.BoundedInterpolation;
import ac.rook.core.entity.interpolation.deferred.DeferredInterpolation;
import ac.rook.core.entity.interpolation.flight.CulledPath;
import ac.rook.core.entity.interpolation.handler.InterpolationHandler;
import ac.rook.core.entity.interpolation.handler.PossibleHandlers;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.UpdateTicks;
import ac.rook.core.math.Area;
import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// where the client may have an entity on its way to where the server moved it
public final class EntityInterpolation {

    private static final long NOT_AT_REST = Long.MAX_VALUE;
    private static final long NOT_DRIVEN = Long.MIN_VALUE;
    private static final int MAX_HANDLERS = 16;
    private static final int MAX_HANDLERS_26_3 = 8;

    private final EntityUpdates updates;
    private final UpdateTicks ticks;
    private final TickRate rate;
    private final int maxHandlers;
    private final PossibleHandlers possible = new PossibleHandlers();
    private final InterpolationHandler.Factory handlers;
    private final UpdateMerge updateMerge;
    private final PossiblePosition handlerBounds = new PossiblePosition();

    private @Nullable BoundedInterpolation bounded;
    private @Nullable DeferredInterpolation deferred;
    private boolean noAi;
    private long tick;
    private long drivenBefore = NOT_DRIVEN;
    private List<EntityUpdate> toDriver = List.of();
    private List<EntityUpdate> ignored = List.of();
    private long restingSince = NOT_AT_REST;
    private boolean resting;

    public EntityInterpolation(
            InterpolationHandler handler,
            InterpolationHandler.Factory handlers,
            EntityUpdates updates,
            UpdateTicks ticks,
            TickRate rate,
            int maxHandlers,
            long tick) {
        this.updates = updates;
        this.ticks = ticks;
        this.rate = rate;
        this.maxHandlers = maxHandlers;
        this.handlers = handlers;
        this.updateMerge = new UpdateMerge(updates, ticks, possible);
        this.tick = tick;

        possible.reset(handler, 0);
    }

    public static int maxHandlers(Protocol protocol) {
        boolean release263 = protocol.isAtLeast(Release.V26_3) && protocol.isBefore(Release.V26_4);
        return release263 ? MAX_HANDLERS_26_3 : MAX_HANDLERS;
    }

    public void advanceTo(long target) {
        boolean regular = rate.regularSince(tick);
        if (resting && regular) {
            tick = Math.max(tick, target);
            return;
        }
        boolean wasAtRest = tick < target && atRest();
        if (tick < target) {
            updates.storeLast(updates.bounds());
        }
        resting = false;
        if (!regular) {
            bounded().start(possible, tick);
        }
        if (isBounded()) {
            resumeFromBounds(target);
        }
        if (!isBounded()) {
            interpolateTo(target);
        }
        if (!isBounded()) {
            removeApplied();
        }
        clearDeferred();
        resting = wasAtRest && atRest();
    }

    private void clearDeferred() {
        if (deferred != null) {
            deferred.clear();
        }
    }

    private BoundedInterpolation bounded() {
        if (bounded == null) {
            bounded = new BoundedInterpolation(updates, ticks, handlers);
            bounded.setNoAi(noAi);
        }
        return bounded;
    }

    private boolean isBounded() {
        return bounded != null && bounded.active();
    }

    private void resumeFromBounds(long target) {
        if (!rate.regularSince(tick)) {
            bounded().clockUnknown();
        }
        BoundedInterpolation.Resumed resumed = bounded().resume(tick, target, rate.frozenUntil());
        if (resumed == null) {
            tick = Math.max(tick, target);
            return;
        }
        possible.reset(resumed.handler(), 0);
        tick = resumed.tick();
        interpolateTo(target);
    }

    private void interpolateTo(long target) {
        if (!possible.apply(updates, ticks, tick, tick == drivenBefore ? toDriver : ignored)) {
            interpolateBounded(target);
            return;
        }
        possible.mergeSame();
        possible.dropImpossible(updates, ticks, tick);
        if (possible.size() == 0) {
            bounded().start(possible, tick);
            return;
        }
        while (tick < target) {
            if (possible.idle() && skipIdleTicks(target)) {
                continue;
            }
            if (tick == target - 1) {
                updates.storeLast(possible.position(handlerBounds));
            }
            possible.interpolate();
            tick++;
            boolean succeeded = possible.apply(updates, ticks, tick, tick == drivenBefore ? toDriver : ignored)
                    && possible.size() <= maxHandlers;
            if (!succeeded) {
                interpolateBounded(target);
                return;
            }
            possible.mergeSame();
        }
    }

    private void interpolateBounded(long target) {
        bounded().start(possible, tick);
        resumeFromBounds(target);
    }

    private boolean skipIdleTicks(long target) {
        long due = Math.min(possible.nextDue(updates, ticks), target);
        if (due <= tick + 1) {
            return false;
        }
        possible.interpolate();
        tick = due - 1;
        return true;
    }

    private void removeApplied() {
        int applied = possible.appliedByAll();
        updates.removeFirst(applied);
        possible.removeApplied(applied);
        while (!toDriver.isEmpty()
                && (updates.size() == 0
                        || toDriver.getFirst().ping() < updates.get(0).ping())) {
            EntityUpdate removed = toDriver.removeFirst();
            if (!ignored.isEmpty()) {
                ignored.remove(removed);
            }
        }
        updates.resetBounds(possible.bounds(handlerBounds));
    }

    public boolean tightenBounds() {
        if (deferred == null || !deferred.waiting()) {
            return false;
        }
        advanceTo(deferred.tick());
        return true;
    }

    public void addToDriven(EntityUpdate update) {
        if (toDriver.isEmpty()) {
            toDriver = new ArrayList<>();
        }
        toDriver.add(update);
        add(update);
    }

    public void ignore(EntityUpdate update) {
        if (toDriver.contains(update)) {
            if (ignored.isEmpty()) {
                ignored = new ArrayList<>();
            }
            ignored.add(update);
        }
    }

    public boolean add(EntityUpdate update) {
        mergeBefore(update.tick());
        boolean wasAtRest = atRest();
        startMoving();
        updates.add(update);
        if (deferred != null) {
            deferred.add(update);
        }
        limitStored(update);
        return wasAtRest;
    }

    private void mergeBefore(long packetTick) {
        if (updates.size() == 0) {
            return;
        }
        if (isBounded()) {
            resumeFromBounds(packetTick - 1);
            return;
        }
        if (rate.frozenUntil() > tick) {
            advanceTo(packetTick - 1);
            return;
        }
        boolean movesOn = packetTick - updates.lastTick() <= 1;
        if (!movesOn) {
            tick = updateMerge.mergeBefore(packetTick, tick);
        }
        if (updates.size() == 0) {
            clearDeferred();
        }
    }

    private void limitStored(EntityUpdate newest) {
        int deferredUpdates = deferred != null ? deferred.handled() : 0;
        if (updates.size() - deferredUpdates <= EntityUpdates.MAX_STORED) {
            return;
        }
        boolean noneHandled = !ticks.known(ticks.latest(updates.get(deferredUpdates)));
        if (noneHandled) {
            return;
        }
        for (int index = updates.size() - 1; index >= deferredUpdates; index--) {
            long handled = ticks.latest(updates.get(index));
            if (ticks.known(handled) && handled < newest.tick()) {
                defer(handled, index + 1);
                return;
            }
        }
        advanceTo(newest.tick() - 1);
    }

    private void defer(long target, int handled) {
        if (isBounded() || !rate.regularSince(tick)) {
            advanceTo(target);
            return;
        }
        if (deferred == null) {
            deferred = new DeferredInterpolation(updates, ticks, possible);
        }
        if (deferred.tryWait(target, handled)) {
            tick = deferred.dropFinished(tick);
        } else {
            advanceTo(target);
        }
    }

    public boolean atRest() {
        return resting || !isBounded() && updates.size() == 0 && possible.idle();
    }

    // after the tick it is advanced to, whatever the client is yet to receive
    public TriState interpolating() {
        if (resting) {
            return TriState.FALSE;
        }
        return isBounded() ? TriState.UNKNOWN : possible.interpolating();
    }

    public boolean atRestAllTick() {
        if (!atRest()) {
            restingSince = NOT_AT_REST;
            return false;
        }
        restingSince = Math.min(restingSince, tick);
        return restingSince < tick;
    }

    private void startMoving() {
        resting = false;
        restingSince = NOT_AT_REST;
    }

    public void moved(double distance) {
        startMoving();
        tightenBounds();
        bounded().moved(distance, possible, tick);
    }

    public void rotated() {
        resting = false;
        possible.rotated();
    }

    public void placeWithin(PossiblePosition box) {
        tightenBounds();
        updates.include(box);
        moved(0.0);
    }

    // Entity.isLocalInstanceAuthoritative: an interpolation from before goes on under the player, with its own motion
    // added
    public void driven(PossiblePosition sent, Rotation rotation, Area motion, long tick) {
        advanceTo(tick);
        if (isBounded()) {
            resumeDriven(sent, rotation, tick);
        }
        if (this.tick == tick) {
            possible.interpolate();
            this.tick++;
        }
        drivenBefore = tick + 1;
        possible.driven(sent, rotation, motion);
        updates.resetBounds(possible.bounds(handlerBounds));
        startMoving();
    }

    // what the player sends is where it stands, or where its interpolation takes it
    private void resumeDriven(PossiblePosition sent, Rotation rotation, long tick) {
        InterpolationHandler from = handlers.create(new PossiblePosition(updates.bounds()).include(sent), sent);
        from.setNoAi(noAi);
        EntityUpdate target =
                new EntityUpdate.Sync(sent.minX(), sent.minY(), sent.minZ(), null, rotation, 0, (int) tick);
        placeAt(sent, tick);
        possible.mayInterpolate(from, target);
        int received = 0;
        while (received < updates.size() && ticks.earliest(updates.get(received)) <= tick) {
            received++;
        }
        possible.mayHaveApplied(received);
    }

    public void placeAt(PossiblePosition position, long tick) {
        advanceTo(tick);
        InterpolationHandler handler = handlers.create(position, position);
        handler.setNoAi(noAi);
        possible.reset(handler, 0);
        if (bounded != null) {
            bounded.stop();
        }
        updates.resetBounds(position);
        startMoving();
    }

    public void setNoAi(boolean noAi) {
        if (noAi == this.noAi) {
            return;
        }
        tightenBounds();
        this.noAi = noAi;
        if (bounded != null) {
            bounded.setNoAi(noAi);
        }
        boolean mayBeMoving = isBounded() || updates.size() > 0 || possible.endsBy(tick, tick, List.of()) > tick;
        if (mayBeMoving) {
            moved(0.0);
        } else {
            possible.setNoAi(noAi);
        }
    }

    public PossiblePosition position(PossiblePosition into) {
        tightenBounds();
        return isBounded() ? bounded().position(tick, into) : possible.position(into);
    }

    public CulledPath culledPath() {
        return isBounded() ? CulledPath.NONE : possible.culledPath();
    }

    public long steps() {
        return possible.steps();
    }

    public int handlers() {
        return isBounded() ? 0 : possible.size();
    }
}
