/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.lunar;

import ac.rook.core.state.TriState;

// whether the player's own inventory is open, which vanilla never sends and Lunar Client does. Unknown until the client
// is known to report it and was seen without a screen. A report only ever counts against the player
public final class InventoryReports {
    private boolean on;
    private TriState open = TriState.UNKNOWN;
    private boolean missing;

    public TriState open() {
        return on ? open : TriState.UNKNOWN;
    }

    // a plugin on a proxy may have turned the reports off, so the first missing one turns them on again
    public boolean firstMissing() {
        if (missing || !open().isFalse()) {
            return false;
        }
        missing = true;
        return true;
    }

    void start() {
        if (!on) {
            on = true;
            open = TriState.UNKNOWN;
        }
    }

    void stop() {
        on = false;
    }

    void opened() {
        open = TriState.TRUE;
    }

    void closed() {
        open = TriState.FALSE;
    }

    // Minecraft.setScreen lets go of the movement keys. The creative inventory becomes the own one with the game mode
    public void tickEnd(boolean walking, boolean mayBeCreative) {
        if (mayBeCreative) {
            open = TriState.UNKNOWN;
        } else if (walking && !open.isTrue()) {
            open = TriState.FALSE;
        }
    }
}
