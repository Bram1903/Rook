/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.handler;

import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.PossiblePosition;
import lombok.Getter;

import java.util.List;

public final class NoOpInterpolationHandler implements InterpolationHandler {

    @Getter
    private final PossiblePosition position;

    public NoOpInterpolationHandler(PossiblePosition position) {
        this.position = new PossiblePosition(position);
    }

    @Override
    public boolean interpolateTo(EntityUpdate update) {
        endAfter(update, true, position, position);
        return true;
    }

    @Override
    public void interpolate() {}

    @Override
    public boolean hasActiveInterpolation() {
        return false;
    }

    @Override
    public void bounds(PossiblePosition into) {
        into.set(position);
    }

    @Override
    public boolean sameState(InterpolationHandler other) {
        return other instanceof NoOpInterpolationHandler;
    }

    @Override
    public void includePosition(InterpolationHandler other) {
        position.include(other.position());
    }

    @Override
    public long endsBy(long tick, long lastUpdateTick, List<EntityUpdate> updates) {
        return Math.max(tick, lastUpdateTick);
    }

    @Override
    public boolean endAfter(EntityUpdate update, boolean endKnown, PossiblePosition end, PossiblePosition bounds) {
        switch (update) {
            case EntityUpdate.Move move -> move.end(end);
            case EntityUpdate.SteppedMove move -> move.end(end);
            case EntityUpdate.Rotate _, EntityUpdate.OfFlight _ -> {
                return endKnown;
            }
            case EntityUpdate.Sync sync -> sync.end(end);
            case EntityUpdate.Teleport teleport -> {
                teleport.destination(bounds, end);
                return !teleport.relativePosition();
            }
            case EntityUpdate.SetPos setPos -> {
                setPos.destination(bounds, end);
                return !setPos.mayStay();
            }
            case EntityUpdate.MinecartSteps _ -> {
                return endKnown;
            }
        }
        return true;
    }

    @Override
    public boolean restartsOn(EntityUpdate update) {
        boolean moves = !(update instanceof EntityUpdate.Rotate) && !(update instanceof EntityUpdate.OfFlight);
        boolean mayStay = update instanceof EntityUpdate.SetPos setPos && setPos.mayStay();
        boolean relative = update instanceof EntityUpdate.Teleport teleport && teleport.relativePosition();
        return moves && !mayStay && !relative;
    }

    @Override
    public void endAt(PossiblePosition end) {
        position.set(end);
    }

    @Override
    public InterpolationHandler copy() {
        return new NoOpInterpolationHandler(position);
    }
}
