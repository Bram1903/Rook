/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.handler.steps;

import ac.rook.core.entity.interpolation.handler.InterpolationHandler;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.PossiblePosition;
import lombok.Getter;

import java.util.List;

public final class NewMinecartInterpolationHandler implements InterpolationHandler {

    private static final int POS_ROT_LERP_TICKS = 3; // NewMinecartBehavior.lerpClientPositionAndRotation
    private static final int MAX_WAIT = 2;

    @Getter
    private final PossiblePosition position;

    private final PossiblePosition oldLerp;
    private final PossiblePosition snapped = new PossiblePosition();
    private RemainingSteps lerpSteps;
    private RemainingSteps currentLerpSteps;
    private double currentLerpStepsTotalWeight;
    private int lerpDelay;

    public NewMinecartInterpolationHandler(PossiblePosition position) {
        this.position = new PossiblePosition(position);
        this.oldLerp = new PossiblePosition(position);
        this.lerpSteps = new RemainingSteps();
        this.currentLerpSteps = new RemainingSteps();
    }

    private NewMinecartInterpolationHandler(NewMinecartInterpolationHandler other) {
        this.position = new PossiblePosition(other.position);
        this.oldLerp = new PossiblePosition(other.oldLerp);
        this.lerpSteps = other.lerpSteps.copy();
        this.currentLerpSteps = other.currentLerpSteps.copy();
        this.currentLerpStepsTotalWeight = other.currentLerpStepsTotalWeight;
        this.lerpDelay = other.lerpDelay;
    }

    @Override
    public boolean interpolateTo(EntityUpdate update) {
        switch (update) {
            case EntityUpdate.MinecartSteps steps -> {
                for (int step = 0; step < steps.size(); step++) {
                    lerpSteps.add(steps.x(step), steps.y(step), steps.z(step), steps.weight(step));
                }
            }
            case EntityUpdate.Move move -> position.set(move.end(snapped));
            case EntityUpdate.SteppedMove move -> position.set(move.end(snapped));
            case EntityUpdate.Sync sync -> position.set(sync.end(snapped));
            case EntityUpdate.Teleport teleport -> position.set(teleport.destination(position, snapped));
            case EntityUpdate.SetPos setPos -> position.set(setPos.destination(position, snapped));
            case EntityUpdate.Rotate _, EntityUpdate.OfFlight _ -> {}
        }
        return true;
    }

    @Override
    public void interpolate() {
        if (--lerpDelay <= 0) {
            takeWaitingSteps();
        }
        if (!currentLerpSteps.isEmpty()) {
            cartLerpPosition();
        }
    }

    private void takeWaitingSteps() {
        lerpDelay = 0;
        oldLerp.set(position);
        currentLerpSteps.clear();
        if (lerpSteps.isEmpty()) {
            return;
        }
        RemainingSteps waiting = lerpSteps;
        lerpSteps = currentLerpSteps;
        currentLerpSteps = waiting;
        currentLerpStepsTotalWeight = totalWeight(waiting);
        lerpDelay = currentLerpStepsTotalWeight == 0.0 ? 0 : POS_ROT_LERP_TICKS;
    }

    private void cartLerpPosition() {
        boolean lastTick = lerpDelay == 1;
        // the float partial tick may stop short of the last step or go on to one of no weight, and the end holds both
        if (lastTick && currentLerpSteps.end(position)) {
            return;
        }
        float alpha = (POS_ROT_LERP_TICKS - lerpDelay + 1.0F) / 3.0F;
        float countUp = 0.0F;
        float indexedPartialTick = 1.0F;
        int index = currentLerpSteps.size() - 1;
        for (int step = 0; step < currentLerpSteps.size(); step++) {
            float weight = currentLerpSteps.weight(step);
            if (!(weight <= 0.0F)) {
                countUp += weight;
                if (countUp >= currentLerpStepsTotalWeight * alpha) {
                    float current = countUp - weight;
                    indexedPartialTick = (float) ((alpha * currentLerpStepsTotalWeight - current) / weight);
                    index = step;
                    break;
                }
            }
        }
        PossiblePosition previous = index > 0 ? currentLerpSteps.position(index - 1) : oldLerp;
        position.lerp(indexedPartialTick, previous, currentLerpSteps.position(index));
    }

    @Override
    public boolean hasActiveInterpolation() {
        return !currentLerpSteps.isEmpty() || !lerpSteps.isEmpty();
    }

    @Override
    public void bounds(PossiblePosition into) {
        into.set(position);
        if (!currentLerpSteps.isEmpty()) {
            into.include(oldLerp);
            currentLerpSteps.includeInto(into);
        }
        lerpSteps.includeInto(into);
        if (hasActiveInterpolation()) {
            into.inflate(EntityUpdate.MinecartSteps.PARTIAL_TICK_ROUNDING);
        }
    }

    @Override
    public boolean sameState(InterpolationHandler other) {
        return other instanceof NewMinecartInterpolationHandler minecart
                && minecart.lerpDelay == lerpDelay
                && Double.compare(minecart.currentLerpStepsTotalWeight, currentLerpStepsTotalWeight) == 0
                && minecart.currentLerpSteps.sameAs(currentLerpSteps)
                && minecart.lerpSteps.sameAs(lerpSteps);
    }

    @Override
    public void includePosition(InterpolationHandler other) {
        NewMinecartInterpolationHandler minecart = (NewMinecartInterpolationHandler) other;
        position.include(minecart.position);
        oldLerp.include(minecart.oldLerp);
    }

    @Override
    public long endsBy(long tick, long lastUpdateTick, List<EntityUpdate> updates) {
        long endsBy = Math.max(tick, tick + lerpDelay - 1);
        if (!lerpSteps.isEmpty()) {
            endsBy = tick + Math.max(lerpDelay, 1) - 1 + POS_ROT_LERP_TICKS;
        }
        if (updates.isEmpty()) {
            return endsBy;
        }
        return Math.max(endsBy, lastUpdateTick + MAX_WAIT + POS_ROT_LERP_TICKS);
    }

    @Override
    public boolean endAfter(EntityUpdate update, boolean endKnown, PossiblePosition end, PossiblePosition bounds) {
        return switch (update) {
            case EntityUpdate.Rotate _ -> endKnown;
            case EntityUpdate.MinecartSteps steps -> steps.end(end);
            default -> false;
        };
    }

    @Override
    public boolean restartsOn(EntityUpdate update) {
        return false;
    }

    @Override
    public void endAt(PossiblePosition end) {
        position.set(end);
        oldLerp.set(end);
        lerpSteps.clear();
        currentLerpSteps.clear();
        currentLerpStepsTotalWeight = 0.0;
        lerpDelay = 0;
    }

    @Override
    public InterpolationHandler copy() {
        return new NewMinecartInterpolationHandler(this);
    }

    private static double totalWeight(RemainingSteps steps) {
        double total = 0.0;
        for (int step = 0; step < steps.size(); step++) {
            total += steps.weight(step);
        }
        return total;
    }
}
