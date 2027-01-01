/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.lookup;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

record KeyLookup(int keys) {

    static final EventType<KeyLookup> TYPE = EventType.of("lookup", Field.number("keys", KeyLookup::keys));
}
