/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.export;

import ac.rook.core.recording.chat.ChatRedaction;
import ac.rook.core.recording.file.write.RecordingCopy;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.saved.SavedRecordings;
import ac.rook.plugin.storage.object.folder.AtomicFiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

// copies of recordings in a folder of their own, for staff to send to somebody
public final class RecordingExports {

    private static final String WITH_CHAT = "-chat.rook"; // so nobody sends the one for the other

    private final SavedRecordings recordings;
    private final RecordingCopy copies;
    private final Path folder;

    public RecordingExports(SavedRecordings recordings, RecordingCopy copies, Path folder) {
        this.recordings = recordings;
        this.copies = copies;
        this.folder = folder;
    }

    // empty where the recording is gone
    Optional<Path> write(RecordingDetails recording, boolean chat) throws IOException {
        Optional<Path> stored = recordings.load(recording);
        if (stored.isEmpty()) {
            return Optional.empty();
        }
        Path export = folder.resolve(
                chat ? recording.name().text() + WITH_CHAT : recording.name().file());
        AtomicFiles.write(export, file -> write(stored.get(), file, chat));
        return Optional.of(export);
    }

    private void write(Path stored, Path export, boolean chat) throws IOException {
        if (chat) {
            Files.copy(stored, export);
        } else {
            copies.write(stored, export, new ChatRedaction());
        }
    }
}
