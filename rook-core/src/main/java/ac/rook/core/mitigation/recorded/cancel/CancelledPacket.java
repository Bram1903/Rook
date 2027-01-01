/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.recorded.cancel;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

public record CancelledPacket(String packet, long serial, CancelReason reason) {

    public static final EventType<CancelledPacket> TYPE = EventType.of(
            "drop",
            Field.text("packet", CancelledPacket::packet),
            Field.number("serial", CancelledPacket::serial),
            Field.text("cause", cancelled -> cancelled.reason().kind()),
            Field.text("by", cancelled -> cancelled.reason().by()));
}
