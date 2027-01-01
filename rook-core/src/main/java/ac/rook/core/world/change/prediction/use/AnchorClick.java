/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use;

import ac.rook.core.state.TriState;
import ac.rook.core.world.change.prediction.server.AnchorCharges;
import org.jspecify.annotations.Nullable;

// used is whether the anchor takes the click, which then places nothing
record AnchorClick(
        TriState charged, TriState used, @Nullable AnchorCharges charges) {

    static final AnchorClick NONE = new AnchorClick(TriState.FALSE, TriState.FALSE, null);
}
