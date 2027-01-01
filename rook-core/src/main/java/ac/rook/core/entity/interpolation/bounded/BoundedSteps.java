/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.bounded;

import ac.rook.core.entity.interpolation.handler.InterpolationHandler;
import ac.rook.core.entity.interpolation.handler.steps.RemainingSteps;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.SteppedPath;

final class BoundedSteps {

    private static final double ROUNDING = 1.0E-3;

    private final InterpolationHandler handler;
    private final RemainingSteps steps = new RemainingSteps();
    private final PossiblePosition passed = new PossiblePosition();
    private final PossiblePosition target = new PossiblePosition();
    private final PossiblePosition partial = new PossiblePosition();
    private double weight;
    private double remaining;
    private double minRemaining;
    private int sinceUpdate;
    private int maxSinceUpdate;
    private boolean leftover;
    private long tick;

    BoundedSteps(InterpolationHandler handler) {
        this.handler = handler;
    }

    void start(PossiblePosition position, double remaining, long tick) {
        this.remaining = remaining;
        this.sinceUpdate = 0;
        this.leftover = false;
        this.tick = tick;
        startAround(position, position);
    }

    void startAround(PossiblePosition position, PossiblePosition target) {
        steps.clear();
        weight = 0.0;
        minRemaining = 0.0;
        passed.set(position);
        this.target.set(target);
    }

    void clockUnknown() {
        remaining = Double.POSITIVE_INFINITY;
        minRemaining = 0.0;
    }

    boolean clockKnown() {
        return remaining != Double.POSITIVE_INFINITY;
    }

    // nextUpdate is the first tick in which the client may handle one more
    void advanceTo(long target, long nextUpdate, long leftoverTick) {
        while (tick < target && remaining > 0.0 && clockKnown()) {
            remaining = handler.weightAfterTick(remaining, tick < nextUpdate ? sinceUpdate : 0);
            minRemaining = handler.weightAfterTick(minRemaining, maxSinceUpdate);
            sinceUpdate++;
            maxSinceUpdate++;
            tick++;
            leftover = tick > leftoverTick;
            if (!leftover) {
                dropPassed();
            }
        }
        tick = Math.max(tick, target);
    }

    private void dropPassed() {
        while (!steps.isEmpty() && remaining + ROUNDING <= weight - steps.firstWeight()) {
            weight -= steps.firstWeight();
            passed.set(steps.firstPosition());
            steps.removeFirst();
        }
    }

    void rotated() {
        remaining += handler.weight(null);
        minRemaining = 0.0;
        sinceUpdate = 0;
    }

    void add(EntityUpdate update, PossiblePosition end, long earliest) {
        sinceUpdate = 0;
        if (handler.restartsOn(update)) {
            passAll();
        }
        SteppedPath path = update.path();
        // AbstractInterpolationHandler ignores an update equal to its target, so its weight may never count
        boolean mayBeIgnored = target.contains(end);
        target.set(end);
        if (mayBeIgnored || !clockKnown()) {
            remaining += Math.max(handler.weight(null), handler.weight(path));
            passed.include(end);
            minRemaining = 0.0;
            return;
        }
        maxSinceUpdate = (int) Math.max(0, tick - earliest);
        if (path == null) {
            step(end, handler.weight(null));
            return;
        }
        for (int index = 0; index < path.size(); index++) {
            step(end.set(path.x(index), path.y(index), path.z(index)), path.ticks(index));
        }
    }

    void set(BoundedSteps other) {
        steps.clear();
        for (int index = 0; index < other.steps.size(); index++) {
            steps.add(other.steps.position(index), other.steps.weight(index));
        }
        passed.set(other.passed);
        target.set(other.target);
        weight = other.weight;
        remaining = other.remaining;
        minRemaining = other.minRemaining;
        sinceUpdate = other.sinceUpdate;
        maxSinceUpdate = other.maxSinceUpdate;
        leftover = other.leftover;
        tick = other.tick;
    }

    private void passAll() {
        minRemaining = 0.0;
        steps.includeInto(passed);
        steps.clear();
        weight = 0.0;
    }

    private void step(PossiblePosition end, float stepWeight) {
        steps.add(end, stepWeight);
        weight += stepWeight;
        remaining += stepWeight;
        double left = stepWeight;
        for (int since = 0; since < maxSinceUpdate && left > 0.0; since++) {
            left = handler.weightAfterTick(left, since);
        }
        minRemaining += left;
    }

    private void start(PossiblePosition into) {
        into.set(passed);
        double taken = weight - remaining - ROUNDING;
        if (taken > 0.0 && !leftover && !steps.isEmpty()) {
            into.lerp(Math.min(1.0, taken / steps.firstWeight()), passed, steps.firstPosition());
        }
    }

    PossiblePosition bounds(PossiblePosition into) {
        start(into);
        steps.includeInto(into);
        return into;
    }

    PossiblePosition position(PossiblePosition into) {
        start(into);
        double ahead = weight;
        PossiblePosition from = passed;
        for (int index = 0; index < steps.size(); index++) {
            PossiblePosition end = steps.position(index);
            ahead -= steps.weight(index);
            double beyond = minRemaining - ROUNDING - ahead;
            if (beyond > 0.0) {
                return into.include(partial.lerp(Math.max(0.0, 1.0 - beyond / steps.weight(index)), from, end));
            }
            into.include(end);
            from = end;
        }
        return into;
    }
}
