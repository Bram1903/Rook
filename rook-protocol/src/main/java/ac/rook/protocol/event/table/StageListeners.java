/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.table;

import ac.rook.protocol.event.RegisteredListener;
import ac.rook.protocol.event.packet.StageListener;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.packet.Packet;

public record StageListeners(
        RegisteredListener<StageListener<Packet, ListenContext>>[] listen,
        RegisteredListener<StageListener<Packet, AfterContext>>[] after) {
    boolean any() {
        return listen.length + after.length > 0;
    }
}
