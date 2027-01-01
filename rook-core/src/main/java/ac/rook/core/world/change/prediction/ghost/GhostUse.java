/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.ghost;

import lombok.Getter;

// what the player did with a change the server may not have
@Getter
public final class GhostUse {

    private boolean stoodOn;
    private boolean movedInto;
    private boolean heldBack;
    private boolean mayHaveSwumIn;

    public void standOn() {
        stoodOn = true;
    }

    public void moveInto() {
        movedInto = true;
    }

    public void holdBack() {
        heldBack = true;
    }

    public void swimIn() {
        mayHaveSwumIn = true;
    }

    public void clear() {
        stoodOn = false;
        movedInto = false;
        heldBack = false;
    }

    public boolean counts(GhostOutcome outcome) {
        return stoodOn || movedInto || heldBack && outcome == GhostOutcome.MITIGATED;
    }
}
