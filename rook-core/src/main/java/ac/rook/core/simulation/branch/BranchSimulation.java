/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.branch;

import ac.rook.core.simulation.collision.Bounce;
import ac.rook.core.simulation.collision.MoveCollision;
import ac.rook.core.simulation.collision.sent.UnsentMove;
import ac.rook.core.simulation.input.AiStep;
import ac.rook.core.simulation.push.fluid.EntryCurrent;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.Travel;
import ac.rook.core.simulation.velocity.knockback.ApplyKnockback;
import ac.rook.core.simulation.velocity.start.MountVelocities;

public final class BranchSimulation {

    private final EntryCurrent entryCurrent;
    private final ApplyKnockback applyKnockback;
    private final UnsentMove unsentMove;
    private final MountVelocities mountVelocities;
    private final Travel travel;
    private final AiStep aiStep;
    private final MoveCollision moveCollision;
    private final Bounce bounce;

    public BranchSimulation(
            EntryCurrent entryCurrent,
            ApplyKnockback applyKnockback,
            MountVelocities mountVelocities,
            Travel travel,
            AiStep aiStep,
            MoveCollision moveCollision,
            Bounce bounce) {
        this.entryCurrent = entryCurrent;
        this.applyKnockback = applyKnockback;
        this.unsentMove = new UnsentMove(moveCollision);
        this.mountVelocities = mountVelocities;
        this.travel = travel;
        this.aiStep = aiStep;
        this.moveCollision = moveCollision;
        this.bounce = bounce;
    }

    public void simulate(Tick tick, Branch branch) {
        boolean onFoot = !tick.vehicle().mounting() && !tick.mover().vehicle();
        if (onFoot && !branch.hidden()) {
            entryCurrent.widen(tick, branch);
        }
        applyKnockback.apply(tick, branch);
        if (unsentMove.resolve(tick, branch)) {
            return;
        }
        if (tick.vehicle().mounting()) {
            mountVelocities.widen(tick, branch);
        } else if (tick.mover().vehicle()) {
            travel.beforeMove(tick, branch);
            mountVelocities.interpolateRemount(tick, branch);
        } else {
            aiStep.simulate(tick, branch);
        }
        moveCollision.resolve(tick, branch);
        bounce.apply(tick, branch);
    }
}
