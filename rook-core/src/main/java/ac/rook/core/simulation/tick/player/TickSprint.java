/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.player;

import ac.rook.core.state.TriState;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class TickSprint {

    private TriState wasSprinting = TriState.FALSE;
    private TriState sprinting = TriState.FALSE;
    private TriState modifier = TriState.FALSE;
    private TriState restarted = TriState.FALSE;
    private TriState stoppedAgain = TriState.FALSE; // a sprint of the server the client ended in this tick
    private TriState enoughFood = TriState.TRUE;
    private boolean stoppedByWall;
    private boolean forwardWhileImmobile; // LocalPlayer.aiStep looks at it ahead of LivingEntity.aiStep
}
