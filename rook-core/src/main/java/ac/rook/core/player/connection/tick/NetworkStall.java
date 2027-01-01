/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.tick;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

public record NetworkStall(long millis) {

    public static final EventType<NetworkStall> TYPE =
            EventType.of("network-stall", Field.number("millis", NetworkStall::millis));
}
