/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.handler;

import ac.rook.core.entity.interpolation.flight.CulledPath;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.UpdateTicks;
import ac.rook.core.math.Area;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.direction.Rotation;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

// one handler for each number of updates the client may have handled
public final class PossibleHandlers {

    private final PossiblePosition handlerBounds = new PossiblePosition();

    private List<Possibility> possible = new ArrayList<>();
    private List<Possibility> next = new ArrayList<>();

    @Getter
    private long steps;

    public void reset(InterpolationHandler handler, int applied) {
        Possibility first = possible.isEmpty() ? new Possibility(handler, applied) : possible.getFirst();
        first.handler = handler;
        first.applied = applied;
        possible.clear();
        possible.add(first);
    }

    public void startWithin(PossiblePosition bounds, PossiblePosition end, @Nullable Rotation rotation, double weight) {
        boolean includesEnded = any().remainingWeight() != Double.POSITIVE_INFINITY;
        int count = includesEnded ? 2 : 1;
        while (possible.size() > count) {
            possible.removeLast();
        }
        while (possible.size() < count) {
            possible.add(possible.getFirst().copy());
        }
        possible.getFirst().applied = 0;
        possible.getFirst().handler.startWithin(bounds, end, rotation, weight);
        if (includesEnded) {
            possible.getLast().applied = 0;
            possible.getLast().handler.startAtEnd(end, rotation);
        }
    }

    public void mayInterpolate(InterpolationHandler from, EntityUpdate to) {
        InterpolationHandler handler = from.copy();
        handler.interpolateTo(to);
        while (handler.moving()) {
            possible.add(new Possibility(handler.copy(), 0));
            handler.interpolate();
            handler.includePosition(from);
        }
    }

    public void mayHaveApplied(int applied) {
        int count = applied == 0 ? 0 : possible.size();
        for (int index = 0; index < count; index++) {
            Possibility later = possible.get(index).copy();
            later.applied = applied;
            possible.add(later);
        }
    }

    public int size() {
        return possible.size();
    }

    public TriState interpolating() {
        TriState interpolating = TriState.of(any().hasActiveInterpolation());
        for (int index = 0; index < possible.size(); index++) {
            interpolating = TriState.oneOf(
                    interpolating, TriState.of(possible.get(index).handler.hasActiveInterpolation()));
        }
        return interpolating;
    }

    public boolean idle() {
        for (int index = 0; index < possible.size(); index++) {
            if (possible.get(index).handler.moving()) {
                return false;
            }
        }
        return true;
    }

    public void setNoAi(boolean noAi) {
        for (int index = 0; index < possible.size(); index++) {
            possible.get(index).handler.setNoAi(noAi);
        }
    }

    public void driven(PossiblePosition sent, Rotation rotation, Area motion) {
        for (int index = 0; index < possible.size(); index++) {
            possible.get(index).handler.driven(sent, rotation, motion);
        }
        mergeSame();
    }

    public void rotated() {
        for (int index = 0; index < possible.size(); index++) {
            possible.get(index).handler.rotated();
        }
    }

    public void interpolate() {
        for (int index = 0; index < possible.size(); index++) {
            possible.get(index).handler.interpolate();
        }
        steps += possible.size();
    }

    public long nextDue(EntityUpdates updates, UpdateTicks ticks) {
        long due = Long.MAX_VALUE;
        for (int index = 0; index < possible.size(); index++) {
            Possibility each = possible.get(index);
            if (each.applied < updates.size()) {
                due = Math.min(due, ticks.earliest(updates.get(each.applied)));
            }
        }
        return due;
    }

    public boolean apply(EntityUpdates updates, UpdateTicks ticks, long tick, List<EntityUpdate> ignored) {
        if (nextDue(updates, ticks) > tick) {
            return true;
        }
        List<Possibility> after = next;
        after.clear();
        for (int index = 0; index < possible.size(); index++) {
            Possibility each = possible.get(index);
            while (!waits(each, updates, ticks, tick)) {
                EntityUpdate update = updates.get(each.applied);
                boolean mayBePending = ticks.latest(update) > tick;
                if (mayBePending) {
                    after.add(each.copy());
                }
                if (!ignored.contains(update) && !each.handler.interpolateTo(update)) {
                    return false;
                }
                each.applied++;
            }
            after.add(each);
        }
        next = possible;
        possible = after;
        return true;
    }

    public void dropImpossible(EntityUpdates updates, UpdateTicks ticks, long tick) {
        for (int index = possible.size() - 1; index >= 0; index--) {
            Possibility each = possible.get(index);
            boolean missedUpdate = each.applied < updates.size() && ticks.latest(updates.get(each.applied)) <= tick;
            if (missedUpdate) {
                possible.remove(index);
            }
        }
    }

    public void mergeSame() {
        for (int first = 0; first < possible.size(); first++) {
            Possibility merged = possible.get(first);
            for (int second = possible.size() - 1; second > first; second--) {
                Possibility other = possible.get(second);
                if (other.applied == merged.applied && merged.handler.sameState(other.handler)) {
                    merged.handler.includePosition(other.handler);
                    possible.remove(second);
                }
            }
        }
    }

    public int appliedByAll() {
        int applied = Integer.MAX_VALUE;
        for (int index = 0; index < possible.size(); index++) {
            applied = Math.min(applied, possible.get(index).applied);
        }
        return applied;
    }

    public void removeApplied(int applied) {
        for (int index = 0; index < possible.size(); index++) {
            possible.get(index).applied -= applied;
        }
    }

    public PossiblePosition position(PossiblePosition into) {
        into.set(possible.getFirst().handler.position());
        for (int index = 1; index < possible.size(); index++) {
            into.include(possible.get(index).handler.position());
        }
        return into;
    }

    public CulledPath culledPath() {
        CulledPath longest = any().culledPath();
        for (int index = 1; index < possible.size(); index++) {
            CulledPath path = possible.get(index).handler.culledPath();
            longest = path.ticks() > longest.ticks() ? path : longest;
        }
        return longest;
    }

    public PossiblePosition goal(PossiblePosition into) {
        return unite(InterpolationHandler::goal, into);
    }

    private PossiblePosition unite(BiConsumer<InterpolationHandler, PossiblePosition> getter, PossiblePosition into) {
        getter.accept(possible.getFirst().handler, into);
        for (int index = 1; index < possible.size(); index++) {
            getter.accept(possible.get(index).handler, handlerBounds);
            into.include(handlerBounds);
        }
        return into;
    }

    public PossiblePosition remainingGoals(PossiblePosition into) {
        return unite(InterpolationHandler::remainingGoals, into);
    }

    public PossiblePosition bounds(PossiblePosition into) {
        return unite(InterpolationHandler::bounds, into);
    }

    public double remainingWeight() {
        double weight = 0.0;
        for (int index = 0; index < possible.size(); index++) {
            weight = Math.max(weight, possible.get(index).handler.remainingWeight());
        }
        return weight;
    }

    public long endsBy(long tick, long lastUpdateTick, List<EntityUpdate> updates) {
        long endsBy = Long.MIN_VALUE;
        for (int index = 0; index < possible.size(); index++) {
            endsBy = Math.max(endsBy, possible.get(index).handler.endsBy(tick, lastUpdateTick, updates));
        }
        return endsBy;
    }

    public InterpolationHandler any() {
        return possible.getFirst().handler;
    }

    private static boolean waits(Possibility each, EntityUpdates updates, UpdateTicks ticks, long tick) {
        return each.applied == updates.size() || ticks.earliest(updates.get(each.applied)) > tick;
    }

    private static final class Possibility {

        private InterpolationHandler handler;
        private int applied;

        private Possibility(InterpolationHandler handler, int applied) {
            this.handler = handler;
            this.applied = applied;
        }

        private Possibility copy() {
            return new Possibility(handler.copy(), applied);
        }
    }
}
