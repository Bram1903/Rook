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
import ac.rook.protocol.release.Protocol;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class SteppedInterpolationHandler extends AbstractInterpolationHandler {

    private static final long STEP_AFTER_CLOCK_ENDS = 1;

    private final int interpolationSteps;
    private final RemainingSteps remainingSteps;
    private final PossiblePosition lastStep;
    private float currentStepTicks;
    private float remainingTicks;
    private float interpolationSpeed = 1.0F;

    public SteppedInterpolationHandler(
            Protocol protocol, PossiblePosition position, PossiblePosition target, int updateInterval) {
        super(protocol, position, target);
        this.interpolationSteps = updateInterval;
        this.remainingSteps = new RemainingSteps();
        this.lastStep = new PossiblePosition(position);
    }

    private SteppedInterpolationHandler(SteppedInterpolationHandler other) {
        super(other);
        this.interpolationSteps = other.interpolationSteps;
        this.remainingSteps = other.remainingSteps.copy();
        this.lastStep = new PossiblePosition(other.lastStep);
        this.currentStepTicks = other.currentStepTicks;
        this.remainingTicks = other.remainingTicks;
        this.interpolationSpeed = other.interpolationSpeed;
    }

    @Override
    protected boolean startInterpolating(PossiblePosition end, @Nullable SteppedPath path) {
        TriState sameEnd = end.samePoint(target);
        if (path != null && sameEnd.isUnknown()) {
            return false;
        }
        if (!hasActiveInterpolation()) {
            setStartingPoint();
        }
        if (path == null || sameEnd.isTrue()) {
            addStep(end);
        } else {
            addSteps(path);
        }
        return true;
    }

    private void setStartingPoint() {
        lastStep.set(position);
        currentStepTicks = 1.0F;
    }

    private void addStep(PossiblePosition end) {
        remainingSteps.add(end, interpolationSteps);
        remainingTicks += interpolationSteps;
    }

    private void addSteps(SteppedPath path) {
        for (int step = 0; step < path.size(); step++) {
            remainingSteps.add(path.x(step), path.y(step), path.z(step), path.ticks(step));
            remainingTicks += path.ticks(step);
        }
    }

    @Override
    protected void doInterpolate() {
        getNewPositionAndRotation();
        advance();
    }

    private void getNewPositionAndRotation() {
        while (!remainingSteps.isEmpty()) {
            float offset = remainingSteps.firstWeight();
            if (currentStepTicks < offset) {
                position.lerp(currentStepTicks / offset, lastStep, remainingSteps.firstPosition());
                return;
            }
            currentStepTicks -= offset;
            lastStep.set(remainingSteps.firstPosition());
            remainingSteps.removeFirst();
        }
        position.set(target);
    }

    // Level.getRelativeTickSpeed is 1 at the regular rate
    private void advance() {
        float targetSpeed = Math.max(remainingTicks / interpolationSteps, 1.0F);
        interpolationSpeed = interpolationSpeed + 1.0F / interpolationSteps * (targetSpeed - interpolationSpeed);
        float ticks;
        if (interpolationSpeed < remainingTicks) {
            ticks = interpolationSpeed;
        } else {
            ticks = remainingTicks;
            interpolationSpeed = 1.0F;
        }
        currentStepTicks += ticks;
        remainingTicks -= ticks;
    }

    @Override
    protected void cancel() {
        remainingSteps.clear();
        remainingTicks = 0.0F;
        interpolationSpeed = 1.0F;
    }

    @Override
    public boolean hasActiveInterpolation() {
        return !remainingSteps.isEmpty();
    }

    @Override
    public void bounds(PossiblePosition into) {
        remainingGoals(into);
        into.include(position);
        if (hasActiveInterpolation()) {
            into.include(lastStep);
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
        SteppedInterpolationHandler stepped = (SteppedInterpolationHandler) other;
        boolean bothEnded = !hasActiveInterpolation() && !stepped.hasActiveInterpolation();
        if (bothEnded) {
            return true;
        }
        return stepped.remainingSteps.sameAs(remainingSteps)
                && Float.compare(stepped.currentStepTicks, currentStepTicks) == 0
                && Float.compare(stepped.remainingTicks, remainingTicks) == 0
                && Float.compare(stepped.interpolationSpeed, interpolationSpeed) == 0;
    }

    @Override
    protected void includeSteps(AbstractInterpolationHandler other) {
        lastStep.include(((SteppedInterpolationHandler) other).lastStep);
    }

    @Override
    protected void addDelta(PositionDelta delta) {
        delta.addTo(lastStep);
        remainingSteps.addDelta(delta);
    }

    @Override
    public boolean restartsOn(EntityUpdate update) {
        return false;
    }

    @Override
    public long endsBy(long tick, long lastUpdateTick, List<EntityUpdate> updates) {
        long ticksToCome = 0;
        for (int index = 0; index < updates.size(); index++) {
            ticksToCome += Math.max(updates.get(index).pathTicks(), interpolationSteps);
        }
        long ticksLeft = (long) Math.ceil(remainingTicks);
        return Math.max(tick, lastUpdateTick) + ticksLeft + ticksToCome + STEP_AFTER_CLOCK_ENDS;
    }

    @Override
    public void endAt(PossiblePosition end) {
        cancel();
        position.set(end);
        target.set(end);
        lastStep.set(end);
    }

    @Override
    public InterpolationHandler copy() {
        return new SteppedInterpolationHandler(this);
    }
}
