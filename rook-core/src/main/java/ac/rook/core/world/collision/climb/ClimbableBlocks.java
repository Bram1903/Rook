/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.climb;

import ac.rook.core.state.TriState;
import lombok.Getter;
import lombok.Setter;

// LivingEntity.onClimbable, before and after the move
@Getter
@Setter
public final class ClimbableBlocks {

    private TriState before = TriState.FALSE;
    private TriState beforeGliding = TriState.FALSE;
    private TriState after = TriState.FALSE;
    private TriState scaffolding = TriState.FALSE;
    private TriState powderSnow = TriState.FALSE;

    public void clear() {
        before = TriState.FALSE;
        beforeGliding = TriState.FALSE;
        after = TriState.FALSE;
        scaffolding = TriState.FALSE;
        powderSnow = TriState.FALSE;
    }
}
