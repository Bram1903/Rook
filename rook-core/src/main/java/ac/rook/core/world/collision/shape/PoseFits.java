/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.shape;

import ac.rook.core.state.TriState;
import lombok.Getter;
import lombok.Setter;

// Player.canPlayerFitWithinBlocksAndEntitiesWhen, before the move
@Getter
@Setter
public final class PoseFits {

    private TriState standing = TriState.TRUE;
    private TriState crouching = TriState.TRUE;
    private TriState swimming = TriState.TRUE;

    public void setAll(TriState fits) {
        standing = fits;
        crouching = fits;
        swimming = fits;
    }

    public void includeUnknown() {
        standing = standing.or(TriState.UNKNOWN);
        crouching = crouching.or(TriState.UNKNOWN);
        swimming = swimming.or(TriState.UNKNOWN);
    }
}
