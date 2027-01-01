/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.packet;

import java.util.UUID;

// the client of the viewer may have the same player or boss bar
public final class ViewerUuids {

    private static final long OFFSET = 0x526F6F6B_5265706CL;

    private ViewerUuids() {}

    public static UUID of(UUID recorded) {
        return new UUID(recorded.getMostSignificantBits() ^ OFFSET, recorded.getLeastSignificantBits());
    }
}
