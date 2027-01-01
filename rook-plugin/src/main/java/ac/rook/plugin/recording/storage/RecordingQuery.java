/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage;

import java.util.UUID;

// which recordings to find
public sealed interface RecordingQuery {

    // a player may have had the name of another before
    record OfName(String player) implements RecordingQuery {}

    record OfPlayer(UUID uniqueId) implements RecordingQuery {}

    record Named(String recording) implements RecordingQuery {}

    record Newest() implements RecordingQuery {}
}
