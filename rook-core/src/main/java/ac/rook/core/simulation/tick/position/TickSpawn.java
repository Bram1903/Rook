/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.position;

import ac.rook.core.state.TriState;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class TickSpawn {

    private boolean newPlayer;
    private boolean accepted;
    private boolean firstTick;
    private boolean firstMove;
    private TriState keepsMotion = TriState.FALSE;
    private long knockbacksBefore;
}
