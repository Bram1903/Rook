/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.handler.target;

import ac.rook.core.entity.interpolation.handler.InterpolationHandler;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.SteppedPath;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.release.Protocol;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class LinearInterpolationHandler extends AbstractInterpolationHandler {

    private static final long NEVER = Long.MAX_VALUE;

    private final int interpolationSteps;
    private int remainingSteps;
    private boolean noAi;

    public LinearInterpolationHandler(
            Protocol protocol, PossiblePosition position, PossiblePosition target, int interpolationSteps) {
        super(protocol, position, target);
        this.interpolationSteps = interpolationSteps;
    }

    private LinearInterpolationHandler(LinearInterpolationHandler other) {
        super(other);
        this.interpolationSteps = other.interpolationSteps;
        this.remainingSteps = other.remainingSteps;
        this.noAi = other.noAi;
    }

    @Override
    protected boolean startInterpolating(PossiblePosition end, @Nullable SteppedPath path) {
        remainingSteps = interpolationSteps;
        return true;
    }

    @Override
    protected void doInterpolate() {
        if (noAi) {
            return;
        }
        if (remainingSteps == 1) {
            landOnTarget();
        } else {
            position.lerp(1.0 / remainingSteps, position, target);
        }
        remainingSteps--;
    }

    // Mth.lerp's last step lands on the target but for the last bit, which Rook does not follow
    private void landOnTarget() {
        position.set(target);
    }

    @Override
    protected void cancel() {
        remainingSteps = 0;
    }

    @Override
    public boolean hasActiveInterpolation() {
        return remainingSteps > 0;
    }

    @Override
    public void setNoAi(boolean noAi) {
        this.noAi = noAi;
    }

    @Override
    public boolean moving() {
        return hasActiveInterpolation() && !noAi;
    }

    @Override
    public void bounds(PossiblePosition into) {
        goal(into);
        into.include(position);
    }

    @Override
    protected boolean sameSteps(AbstractInterpolationHandler other) {
        LinearInterpolationHandler handler = (LinearInterpolationHandler) other;
        return handler.remainingSteps == remainingSteps && handler.noAi == noAi;
    }

    @Override
    protected void includeSteps(AbstractInterpolationHandler other) {}

    @Override
    protected void addDelta(PositionDelta delta) {}

    @Override
    public boolean restartsOn(EntityUpdate update) {
        boolean rotation = update instanceof EntityUpdate.Rotate;
        boolean setPos = update instanceof EntityUpdate.SetPos;
        boolean relative = update instanceof EntityUpdate.Teleport teleport && teleport.relativePosition();
        return !rotation && !setPos && !relative;
    }

    @Override
    public long endsBy(long tick, long lastUpdateTick, List<EntityUpdate> updates) {
        boolean stoppedByNoAi = noAi && (hasActiveInterpolation() || !updates.isEmpty());
        if (stoppedByNoAi) {
            return NEVER;
        }
        long lastUpdateEnds = updates.isEmpty() ? tick : lastUpdateTick + interpolationSteps;
        return Math.max(tick + remainingSteps, lastUpdateEnds);
    }

    // the end lies in the box, so a step of any length to it stays in what the first one leaves
    @Override
    public void startWithin(PossiblePosition bounds, PossiblePosition end, @Nullable Rotation rotation, double weight) {
        super.startWithin(bounds, end, rotation, weight);
        remainingSteps = interpolationSteps;
    }

    @Override
    public double weightAfterTick(double weight, int ticksSinceUpdate) {
        return noAi ? weight : weight - weight / interpolationSteps;
    }

    @Override
    public void endAt(PossiblePosition end) {
        position.set(end);
        target.set(end);
        remainingSteps = 0;
    }

    @Override
    public InterpolationHandler copy() {
        return new LinearInterpolationHandler(this);
    }
}
