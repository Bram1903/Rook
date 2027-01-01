/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.save;

import ac.rook.protocol.user.ProtocolUser;

import java.nio.file.Path;
import java.util.Optional;
import java.util.SequencedMap;

public interface RecordingFiles {

    Start start(ProtocolUser user);

    // called on the player's thread. What it returns runs once the file is complete
    Runnable end(ProtocolUser user, ClosedRecording closed);

    // the same for one that is deleted whatever happened in it
    default Runnable discard(ProtocolUser user, ClosedRecording closed) {
        return end(user, closed);
    }

    // of a plugin that saves what would be deleted. Called on the player's thread
    default Optional<PluginSave> pluginSave(ProtocolUser user) {
        return Optional.empty();
    }

    // the player is no longer recorded, whether or not the file is saved. Called on the player's thread
    default void ended(ProtocolUser user) {}

    record Start(Path path, long nanos, SequencedMap<String, String> header) {}
}
