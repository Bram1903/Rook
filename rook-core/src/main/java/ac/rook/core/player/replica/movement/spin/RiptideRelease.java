/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.spin;

import ac.rook.core.state.TriState;

public record RiptideRelease(long tick, double minStrength, double maxStrength, TriState charged) {

    public static final RiptideRelease NONE = new RiptideRelease(-1, 0.0, 0.0, TriState.FALSE);

    public boolean mayLaunch() {
        return charged.canBeTrue() && maxStrength > 0.0;
    }
}
