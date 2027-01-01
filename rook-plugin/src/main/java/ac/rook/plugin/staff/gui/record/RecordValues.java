/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.record;

import ac.rook.plugin.recording.request.RecordStatus;

import java.util.Optional;
import java.util.UUID;

// online is the uuid of the player, empty where they are not online
record RecordValues(RecordStatus status, Optional<UUID> online) {}
