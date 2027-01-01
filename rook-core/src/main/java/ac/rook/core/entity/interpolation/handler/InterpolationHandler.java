/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.handler;

import ac.rook.core.entity.interpolation.flight.CulledPath;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.SteppedPath;
import ac.rook.core.math.Area;
import ac.rook.protocol.geometry.direction.Rotation;
import org.jspecify.annotations.Nullable;

import java.util.List;

// vanilla's InterpolationHandler, with what Rook needs to follow several of them side by side
public interface InterpolationHandler {

    boolean interpolateTo(EntityUpdate update);

    void interpolate();

    boolean hasActiveInterpolation();

    PossiblePosition position();

    default CulledPath culledPath() {
        return CulledPath.NONE;
    }

    default boolean moving() {
        return hasActiveInterpolation();
    }

    default void setNoAi(boolean noAi) {}

    default void driven(PossiblePosition sent, Rotation rotation, Area motion) {
        endAt(sent);
    }

    default void rotated() {}

    void bounds(PossiblePosition into);

    default void goal(PossiblePosition into) {
        bounds(into);
    }

    default void remainingGoals(PossiblePosition into) {
        goal(into);
    }

    long endsBy(long tick, long lastUpdateTick, List<EntityUpdate> updates);

    boolean endAfter(EntityUpdate update, boolean endKnown, PossiblePosition end, PossiblePosition bounds);

    boolean restartsOn(EntityUpdate update);

    default boolean endsOnRotation() {
        return false;
    }

    void endAt(PossiblePosition end);

    default void startAtEnd(PossiblePosition end, @Nullable Rotation rotation) {}

    default void startWithin(
            PossiblePosition bounds, PossiblePosition end, @Nullable Rotation rotation, double weight) {}

    default boolean knowsTargetRotation() {
        return false;
    }

    default @Nullable Rotation targetRotation() {
        return null;
    }

    default float weight(@Nullable SteppedPath path) {
        return 0.0F;
    }

    default double remainingWeight() {
        return Double.POSITIVE_INFINITY;
    }

    default double weightAfterTick(double weight, int ticksSinceUpdate) {
        return weight;
    }

    boolean sameState(InterpolationHandler other);

    void includePosition(InterpolationHandler other);

    InterpolationHandler copy();

    interface Factory {

        InterpolationHandler create(PossiblePosition position, PossiblePosition target);
    }
}
