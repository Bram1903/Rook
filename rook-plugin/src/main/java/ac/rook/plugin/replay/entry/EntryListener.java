/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.entry;

import ac.rook.api.replay.RookReplay;

// what became of a player who was to enter a replay, on any thread
public interface EntryListener {

    void entered(RookReplay replay);

    // also where the replay breaks once they are in it
    void failed(ReplayDenial denial);

    // after everything else, also where they left before they were in it
    void ended();
}
