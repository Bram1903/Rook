/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.move.input;

import lombok.Getter;

@Getter
public final class Paddles {

    private boolean left;
    private boolean right;
    private long sentIn = -1;

    public void sent(boolean left, boolean right, long tick) {
        this.left = left;
        this.right = right;
        this.sentIn = tick;
    }
}
