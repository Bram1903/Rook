/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.player;

import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class TickFlight {

    private final Span flyingSpeed = new Span(0.05F);

    private TriState wasFlying = TriState.FALSE;
    private TriState flying = TriState.FALSE;
    private TriState wasFlyingInTravel = TriState.FALSE;
    private boolean allowed;
    private boolean startedFlying;
    private boolean stoppedFlying;
    private TriState wasFallFlying = TriState.FALSE;
    private TriState fallFlying = TriState.FALSE;
    private int minRockets;
    private int maxRockets;
    private boolean wasBoosted;
}
