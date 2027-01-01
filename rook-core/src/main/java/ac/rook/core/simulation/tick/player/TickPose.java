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
public final class TickPose {

    private TriState sleeping = TriState.FALSE;
    private boolean sleepUpdated;
    private double speedToBed;
    private TriState swimming = TriState.FALSE;
    private TriState crawling = TriState.FALSE;
    private TriState fallFlying = TriState.FALSE;
    private TriState slowed = TriState.UNKNOWN; // LocalPlayer.isMovingSlowly
    private boolean updated;
    private boolean unchanged;
}
