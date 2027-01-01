/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation;

import ac.rook.core.entity.interpolation.handler.InterpolationHandler;
import ac.rook.core.entity.interpolation.handler.PossibleHandlers;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.UpdateTicks;

// after a pause every update has been handled, so only the position the last one ends at is left
final class UpdateMerge {

    private final EntityUpdates updates;
    private final UpdateTicks ticks;
    private final PossibleHandlers possible;
    private final PossiblePosition end = new PossiblePosition();

    UpdateMerge(EntityUpdates updates, UpdateTicks ticks, PossibleHandlers possible) {
        this.updates = updates;
        this.ticks = ticks;
        this.possible = possible;
    }

    long mergeBefore(long packetTick, long tick) {
        if (mayStillMove(packetTick, tick)) {
            return tick;
        }
        InterpolationHandler handler = possible.any();
        if (!endKnown(handler)) {
            return tick;
        }
        handler.endAt(end);
        possible.reset(handler, 0);
        updates.removeFirst(updates.size());
        updates.resetBounds(handler.position());
        return Math.max(tick, packetTick);
    }

    private boolean mayStillMove(long packetTick, long tick) {
        long lastHandled = ticks.latest(updates.last());
        return lastHandled > packetTick || possible.endsBy(tick, lastHandled, updates.list()) > packetTick;
    }

    private boolean endKnown(InterpolationHandler handler) {
        boolean endKnown = false;
        for (int index = 0; index < updates.size(); index++) {
            endKnown = handler.endAfter(updates.get(index), endKnown, end, updates.bounds());
        }
        return endKnown;
    }
}
