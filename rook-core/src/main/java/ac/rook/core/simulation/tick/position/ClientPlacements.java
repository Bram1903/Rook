/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.position;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class ClientPlacements {

    public static final int NONE = -1;

    private int stoodOn = NONE;
    private int endedUpTo = NONE;
    private boolean cancelled;
    private boolean climbed;
    private boolean setsBack;
}
