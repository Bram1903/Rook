/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.collision.sent;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.collision.MoveCollision;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

// LocalPlayer.tickDeath, LocalPlayer.sendPosition while isControlledCamera is false, ClientLevel.tickEntities
public final class UnsentMove {

    private final MoveCollision moveCollision;
    private final Area velocity = new Area();

    public UnsentMove(MoveCollision moveCollision) {
        this.moveCollision = moveCollision;
    }

    public boolean resolve(Tick tick, Branch branch) {
        if (!branch.hidden()) {
            return false;
        }
        velocity.set(branch.movement());
        branch.movement().set(0.0, 0.0, 0.0);
        if (tick.positionSent()) {
            moveCollision.resolve(tick, branch);
        } else {
            branch.offset(0.0);
            branch.stoppedSideways(TriState.FALSE);
        }
        branch.afterMove().set(velocity);
        return true;
    }
}
