/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.handler.target;

import ac.rook.core.entity.interpolation.handler.InterpolationHandler;
import ac.rook.core.entity.interpolation.handler.steps.RemainingSteps;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.SteppedPath;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.release.Protocol;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class WeightedInterpolationHandler extends AbstractInterpolationHandler {

    private final int interpolationSteps;
    private final int updateInterval;
    private final RemainingSteps remainingSteps;
    private final PossiblePosition currentStep;
    private float remainingTicks;
    private float totalWeight;

    public WeightedInterpolationHandler(
            Protocol protocol,
            PossiblePosition position,
            PossiblePosition target,
            int interpolationSteps,
            int updateInterval) {
        super(protocol, position, target);
        this.interpolationSteps = interpolationSteps;
        this.updateInterval = updateInterval;
        this.remainingSteps = new RemainingSteps();
        this.currentStep = new PossiblePosition(position);
    }

    private WeightedInterpolationHandler(WeightedInterpolationHandler other) {
        super(other);
        this.interpolationSteps = other.interpolationSteps;
        this.updateInterval = other.updateInterval;
        this.remainingSteps = other.remainingSteps.copy();
        this.currentStep = new PossiblePosition(other.currentStep);
        this.remainingTicks = other.remainingTicks;
        this.totalWeight = other.totalWeight;
    }

    @Override
    protected boolean startInterpolating(PossiblePosition end, @Nullable SteppedPath path) {
        TriState sameEnd = end.samePoint(target);
        if (path != null && sameEnd.isUnknown()) {
            return false;
        }
        if (path != null && path.startImmediately()) {
            cancel();
        }
        if (!hasActiveInterpolation()) {
            currentStep.set(position);
        }
        if (path == null || sameEnd.isTrue()) {
            addStep(end);
        } else {
            addSteps(path);
        }
        remainingTicks = interpolationSteps;
        return true;
    }

    private void addStep(PossiblePosition end) {
        remainingSteps.add(end, updateInterval);
        totalWeight += updateInterval;
    }

    private void addSteps(SteppedPath path) {
        for (int step = 0; step < path.size(); step++) {
            remainingSteps.add(path.x(step), path.y(step), path.z(step), path.ticks(step));
            totalWeight += path.ticks(step);
        }
    }

    @Override
    protected void doInterpolate() {
        float advanceByWeight = advance();
        boolean ended = !advanceToNextStep(advanceByWeight) || !hasActiveInterpolation();
        if (ended) {
            landOnTarget();
        }
        position.set(currentStep);
    }

    // Level.getRelativeTickSpeed is 1 at the regular rate
    private float advance() {
        float advanceByWeight = totalWeight / remainingTicks;
        totalWeight -= advanceByWeight;
        remainingTicks--;
        return advanceByWeight;
    }

    private boolean advanceToNextStep(float advanceByWeight) {
        float remaining = advanceByWeight;
        while (!remainingSteps.isEmpty()) {
            float weight = remainingSteps.firstWeight();
            if (remaining < weight) {
                float alpha = remaining / weight;
                if (alpha > 0.0F) {
                    currentStep.lerp(alpha, currentStep, remainingSteps.firstPosition());
                }
                remainingSteps.firstWeight(weight - remaining);
                return true;
            }
            remaining -= weight;
            currentStep.set(remainingSteps.firstPosition());
            remainingSteps.removeFirst();
        }
        return false;
    }

    // the weights may round short of the last step, where the client stops under a millionth of a block before the
    // end and takes that step into its next interpolation, which Rook does not follow
    private void landOnTarget() {
        currentStep.set(target);
        cancel();
    }

    @Override
    protected void cancel() {
        remainingSteps.clear();
        remainingTicks = 0.0F;
        totalWeight = 0.0F;
    }

    @Override
    public boolean hasActiveInterpolation() {
        return remainingTicks > 0.0F;
    }

    @Override
    public void bounds(PossiblePosition into) {
        remainingGoals(into);
        into.include(position);
        if (hasActiveInterpolation()) {
            into.include(currentStep);
        }
    }

    @Override
    public void remainingGoals(PossiblePosition into) {
        goal(into);
        if (hasActiveInterpolation()) {
            remainingSteps.includeInto(into);
        }
    }

    @Override
    protected boolean sameSteps(AbstractInterpolationHandler other) {
        WeightedInterpolationHandler weighted = (WeightedInterpolationHandler) other;
        return weighted.remainingSteps.sameAs(remainingSteps)
                && Float.compare(weighted.remainingTicks, remainingTicks) == 0
                && Float.compare(weighted.totalWeight, totalWeight) == 0;
    }

    @Override
    protected void includeSteps(AbstractInterpolationHandler other) {
        currentStep.include(((WeightedInterpolationHandler) other).currentStep);
    }

    @Override
    protected void addDelta(PositionDelta delta) {
        delta.addTo(currentStep);
        remainingSteps.addDelta(delta);
    }

    @Override
    public boolean restartsOn(EntityUpdate update) {
        SteppedPath path = update.path();
        return path != null && path.startImmediately();
    }

    @Override
    public long endsBy(long tick, long lastUpdateTick, List<EntityUpdate> updates) {
        long lastUpdateEnds = updates.isEmpty() ? tick : lastUpdateTick + interpolationSteps;
        return Math.max(tick + (long) Math.min(remainingTicks, interpolationSteps), lastUpdateEnds);
    }

    @Override
    public void endAt(PossiblePosition end) {
        cancel();
        position.set(end);
        currentStep.set(end);
        target.set(end);
    }

    // how much is left of the ticks is not known before the next update, so none of them pass until then
    @Override
    public void startWithin(PossiblePosition bounds, PossiblePosition end, @Nullable Rotation rotation, double weight) {
        super.startWithin(bounds, end, rotation, weight);
        currentStep.set(position);
        remainingSteps.add(target, (float) weight);
        totalWeight = (float) weight;
        remainingTicks = Float.POSITIVE_INFINITY;
    }

    @Override
    public double weightAfterTick(double weight, int ticksSinceUpdate) {
        int ticksLeft = interpolationSteps - ticksSinceUpdate;
        return ticksLeft <= 0 ? 0.0 : weight - weight / ticksLeft;
    }

    @Override
    public double remainingWeight() {
        return totalWeight;
    }

    @Override
    public float weight(@Nullable SteppedPath path) {
        return path == null ? updateInterval : path.totalTicks();
    }

    @Override
    public InterpolationHandler copy() {
        return new WeightedInterpolationHandler(this);
    }
}
