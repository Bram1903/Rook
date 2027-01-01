/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.shared;

import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.storage.RecordingQuery;
import ac.rook.plugin.recording.storage.RecordingStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

// a store that does something right before it has a recording
record DuringSave(RecordingStore store, Step step) implements RecordingStore {

    @FunctionalInterface
    interface Step {

        void run(RecordingDetails recording) throws IOException;
    }

    @Override
    public void save(RecordingDetails details, Path file) throws IOException {
        // an upload that runs has the file open, whoever deletes it
        Path sent = file.resolveSibling("sent");
        Files.copy(file, sent);
        step.run(details);
        store.save(details, sent);
        Files.delete(sent);
    }

    @Override
    public List<RecordingDetails> find(RecordingQuery query) throws IOException {
        return store.find(query);
    }

    @Override
    public boolean load(RecordingDetails recording, Path target) throws IOException {
        return store.load(recording, target);
    }

    @Override
    public void delete(RecordingDetails recording) throws IOException {
        store.delete(recording);
    }
}
