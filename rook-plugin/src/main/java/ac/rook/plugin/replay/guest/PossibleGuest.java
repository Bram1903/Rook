/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.guest;

import java.util.UUID;

public record PossibleGuest(UUID uuid, String name, State state) {

    public enum State {
        WATCHING,
        INVITED,
        FREE,
        // in another replay
        BUSY,
        // with a client that cannot show a replay
        UNSUPPORTED
    }
}
