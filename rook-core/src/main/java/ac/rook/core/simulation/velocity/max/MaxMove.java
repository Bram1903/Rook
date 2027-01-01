/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.max;

import ac.rook.core.simulation.branch.Branches;
import ac.rook.core.simulation.collision.MoveCollision;
import ac.rook.core.simulation.push.block.BlockPush;
import ac.rook.core.simulation.result.UncheckedReason;
import ac.rook.core.simulation.result.offset.Offsets;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.vehicle.MaxSpeed;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.core.simulation.velocity.knockback.ApplyKnockback;
import ac.rook.core.simulation.velocity.start.MountVelocities;
import ac.rook.core.simulation.velocity.start.StartVelocities;

public final class MaxMove {

    private final Branches branches;
    private final Offsets offsets;
    private final MoveCollision moveCollision;
    private final MountVelocities mountVelocities;
    private final BlockPush blockPush = new BlockPush();
    private final MaxPlayerVelocity maxPlayerVelocity = new MaxPlayerVelocity();
    private final LoadingVelocities loadingVelocities;
    private final MaxVehicleVelocity maxVehicleVelocity;
    private final UncontrolledVelocities uncontrolledVelocities;

    public MaxMove(
            Branches branches,
            Offsets offsets,
            MoveCollision moveCollision,
            StartVelocities startVelocities,
            MountVelocities mountVelocities,
            MaxSpeed maxSpeed,
            ApplyKnockback applyKnockback) {
        this.branches = branches;
        this.offsets = offsets;
        this.moveCollision = moveCollision;
        this.mountVelocities = mountVelocities;
        this.loadingVelocities = new LoadingVelocities(startVelocities, maxPlayerVelocity, applyKnockback, blockPush);
        this.maxVehicleVelocity = new MaxVehicleVelocity(maxSpeed);
        this.uncontrolledVelocities = new UncontrolledVelocities(applyKnockback);
    }

    public void collect(Tick tick, UncheckedReason reason, PossibleVelocities before, PossibleVelocities next) {
        boolean onFoot = tick.vehicle().passenger().isFalse();
        boolean anySpeed = reason == UncheckedReason.EXEMPT || reason == UncheckedReason.FLYING;
        boolean staysOnFoot = onFoot && !before.isEmpty();
        // one that sends a position ahead of its first tick is the player before it, which still ticks
        boolean loading = reason == UncheckedReason.NEW_PLAYER && !tick.positionSent();
        if (loading && onFoot) {
            loadingVelocities.collect(tick, before, next);
        } else if (!anySpeed && staysOnFoot) {
            maxPlayerVelocity.collect(tick, before, next);
        } else if (tick.vehicle().unsentMove() || tick.vehicle().uncontrolled()) {
            uncontrolledVelocities.collect(tick, before, next);
        }
    }

    public boolean fits(Tick tick, PossibleVelocities start, PossibleVelocities next) {
        if (tick.mover().vehicle()) {
            maxVehicleVelocity.collect(tick, start, next);
            branches.simulateMax(tick, start, maxVehicleVelocity.motion());
            mountVelocities.interpolate(tick, branches.get(0).movement());
        } else {
            maxPlayerVelocity.collect(tick, start, next);
            branches.simulateMax(tick, start, maxPlayerVelocity.motion());
        }
        blockPush.move(tick, branches.get(0).movement());
        moveCollision.resolve(tick, branches.get(0));
        offsets.measure(tick.collision().entered());
        return offsets.fitted() > 0;
    }
}
