/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position.ridden;

import ac.rook.core.entity.position.YawRange;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PossiblePosition;
import lombok.Getter;

// the interpolation a vehicle was on as the player got on it, which goes on under its rider
public final class MountInterpolation {

    private static final long NEVER = Long.MIN_VALUE;
    private static final long UNTIL_RECEIVED = Long.MAX_VALUE;

    private final EntityUpdates updates;
    private final int interpolationTicks;

    @Getter
    private final PossiblePosition from = new PossiblePosition();

    @Getter
    private final PossiblePosition within = new PossiblePosition();

    @Getter
    private final YawRange yaws = new YawRange();

    private long end = NEVER;
    private long uncontrolledEnd = NEVER;
    private long receivedAt = NEVER;
    private boolean atRest;

    MountInterpolation(EntityUpdates updates, int interpolationTicks) {
        this.updates = updates;
        this.interpolationTicks = interpolationTicks;
    }

    void start(boolean atRest) {
        this.atRest = atRest;
        within.set(from);
        if (!atRest) {
            within.include(updates.bounds());
        }
        end = UNTIL_RECEIVED;
    }

    void startUncontrolled(boolean atRest, long tick) {
        start(atRest);
        end = tick + interpolationTicks;
    }

    void received(PossiblePosition position, long tick) {
        from.include(position);
        within.include(position);
        receivedAt = tick;
        endsWithin(tick);
    }

    boolean receivedIn(long tick) {
        return receivedAt == tick;
    }

    // LocalPlayer.sendChanges sends a move only of a vehicle the client is on by then, which no update moves any more
    public void driven(long tick) {
        endsWithin(tick);
    }

    private void endsWithin(long tick) {
        end = Math.min(end, tick + interpolationTicks);
    }

    void controlLost(long tick) {
        uncontrolledEnd = mayInterpolate(tick) ? Math.min(end, tick + interpolationTicks) : NEVER;
    }

    boolean mayGoOnUncontrolled(long tick) {
        return tick <= uncontrolledEnd;
    }

    boolean isActive(long tick) {
        return tick <= end;
    }

    // InterpolationHandler.interpolateTo starts one even to where the vehicle is
    public boolean mayInterpolate(long tick) {
        return !atRest && isActive(tick);
    }

    public boolean isPending() {
        return end == UNTIL_RECEIVED;
    }
}
