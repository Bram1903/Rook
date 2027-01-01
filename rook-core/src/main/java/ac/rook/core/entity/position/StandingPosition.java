/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position;

import ac.rook.core.entity.interpolation.EntityInterpolation;
import ac.rook.core.entity.riding.Riding;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.client.tick.ClientTicks;
import org.jspecify.annotations.Nullable;

public final class StandingPosition {

    private final EntityInterpolation interpolation;
    private final EntityUpdates updates;
    private final BoundedMoves boundedMoves;
    private final Riding riding;
    private final ClientTicks ticks;
    private final boolean attachedToBlock;
    private final boolean snapsToBlock;
    private final PossiblePosition position = new PossiblePosition();

    StandingPosition(
            EntityInterpolation interpolation,
            EntityUpdates updates,
            BoundedMoves boundedMoves,
            Riding riding,
            ClientTicks ticks,
            boolean attachedToBlock,
            boolean snapsToBlock) {
        this.interpolation = interpolation;
        this.updates = updates;
        this.boundedMoves = boundedMoves;
        this.riding = riding;
        this.ticks = ticks;
        this.attachedToBlock = attachedToBlock;
        this.snapsToBlock = snapsToBlock;
    }

    public @Nullable PossiblePosition bounds() {
        if (attachedToBlock || !riding.vehicleCertain() || !riding.mayStandAlone()) {
            return null;
        }
        long tick = ticks.entityTick();
        boundedMoves.widen(tick);
        interpolation.advanceTo(tick);
        return updates.bounds();
    }

    public @Nullable PossiblePosition position() {
        PossiblePosition bounds = bounds();
        return bounds != null && placeKnown() ? interpolation.position(position) : bounds;
    }

    public @Nullable PossiblePosition unpushedBounds() {
        return boundedMoves.pistonMayPush() ? null : snapped(bounds());
    }

    public @Nullable PossiblePosition unpushedPosition() {
        return boundedMoves.pistonMayPush() ? null : snapped(position());
    }

    private @Nullable PossiblePosition snapped(@Nullable PossiblePosition standing) {
        return standing != null && snapsToBlock ? position.set(standing).inMiddleOfBlock() : standing;
    }

    // LocalPlayer ticks before the entities around it, so it moves among them where their last tick left them
    public @Nullable PossiblePosition aroundPlayer() {
        return withLast(position());
    }

    public @Nullable PossiblePosition aroundVehicle() {
        return withLast(bounds());
    }

    private @Nullable PossiblePosition withLast(@Nullable PossiblePosition standing) {
        if (standing == null || standsStill()) {
            return standing;
        }
        return placeKnown() ? updates.includeLast(position.set(standing)) : null;
    }

    boolean standsStill() {
        return interpolation.atRestAllTick();
    }

    private boolean placeKnown() {
        return !riding.mayBeDrivenByPlayer() && !boundedMoves.onlyBoundsKnown();
    }
}
