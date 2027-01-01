/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig.progress;

import lombok.Getter;

// how much of its block a dig broke, which is broken at 1
@Getter
public final class BreakProgress {

    private float value;
    private float withoutDelay; // as if the client had not waited after its last break

    public void clear() {
        value = 0.0F;
        withoutDelay = 0.0F;
    }

    public void set(BreakProgress other) {
        value = other.value;
        withoutDelay = other.withoutDelay;
    }

    public void add(float ofTick, boolean inDelay) {
        withoutDelay += ofTick;
        if (!inDelay) {
            value += ofTick;
        }
    }
}
