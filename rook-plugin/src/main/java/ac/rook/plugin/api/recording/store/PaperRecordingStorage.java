/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.recording.store;

import ac.rook.api.recording.store.RookRecordingQuery;
import ac.rook.api.recording.store.RookRecordingStorage;
import ac.rook.api.recording.store.RookStoredRecording;
import ac.rook.core.recording.save.PluginSave;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.storage.RecordingQuery;
import ac.rook.plugin.recording.storage.RecordingStorage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

// the storage Rook uses, as a plugin sees it
public record PaperRecordingStorage(RecordingStorage storage) implements RookRecordingStorage {

    @Override
    public void save(RookStoredRecording recording, Path file) throws IOException {
        storage.add(PaperStoredRecording.details(recording), file);
    }

    public RookStoredRecording save(RookStoredRecording recording, Path file, PluginSave save) throws IOException {
        RecordingDetails details = PaperStoredRecording.details(recording);
        if (Files.size(file) != details.bytes()) {
            throw new IOException("The file has " + Files.size(file) + " bytes and the recording " + details.bytes());
        }
        PaperStoredRecording saved = new PaperStoredRecording(details.withPluginSave(save));
        save(saved, file);
        return saved;
    }

    @Override
    public List<RookStoredRecording> find(RookRecordingQuery query) throws IOException {
        return storage.store().find(query(query)).stream()
                .<RookStoredRecording>map(PaperStoredRecording::new)
                .toList();
    }

    @Override
    public boolean load(RookStoredRecording recording, Path target) throws IOException {
        return storage.store().load(PaperStoredRecording.details(recording), target);
    }

    @Override
    public void delete(RookStoredRecording recording) throws IOException {
        storage.delete(PaperStoredRecording.details(recording));
    }

    private static RecordingQuery query(RookRecordingQuery query) {
        return query.id()
                .<RecordingQuery>map(RecordingQuery.Named::new)
                .or(() -> query.playerId().map(RecordingQuery.OfPlayer::new))
                .or(() -> query.playerName().map(RecordingQuery.OfName::new))
                .orElseGet(RecordingQuery.Newest::new);
    }
}
