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
public final class AcceptedTeleport {

    private boolean motionKnown;
    private double motionX;
    private double motionY;
    private double motionZ;
    private double maxMotion;
    private boolean addsToX;
    private boolean addsToY;
    private boolean addsToZ;
    private boolean rotatesMotion;
    private long knockbacksBefore;

    public boolean addsToAny() {
        return addsToX || addsToY || addsToZ;
    }
}
