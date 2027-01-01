/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.saved;

import ac.rook.core.RookLogger;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.storage.RecordingQuery;
import ac.rook.plugin.recording.storage.RecordingStorage;
import ac.rook.plugin.recording.storage.RecordingStore;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

// what staff see of the recordings. Reads files, so never on a server or a connection thread
public final class SavedRecordings {

    private final RecordingStorage storage;

    public SavedRecordings(RecordingStorage storage) {
        this.storage = storage;
    }

    // of the newest recordings, the player recorded last first
    public List<RecordedPlayer> players() throws IOException {
        Map<UUID, List<RecordingDetails>> byPlayer = new LinkedHashMap<>();
        for (RecordingDetails recording : newest()) {
            byPlayer.computeIfAbsent(recording.uniqueId(), _ -> new ArrayList<>())
                    .add(recording);
        }
        return byPlayer.values().stream().map(SavedRecordings::player).toList();
    }

    public List<RecordingDetails> newest() throws IOException {
        return storage.store().find(new RecordingQuery.Newest());
    }

    // newest first
    public List<RecordingDetails> of(UUID player) throws IOException {
        return storage.store().find(new RecordingQuery.OfPlayer(player));
    }

    // of everybody who had the name
    public List<RecordingDetails> of(String player) throws IOException {
        return storage.store().find(new RecordingQuery.OfName(player));
    }

    // the recording of that name, or the newest one of the player
    public Optional<RecordingDetails> named(String name) throws IOException {
        List<RecordingDetails> named = storage.store().find(new RecordingQuery.Named(name));
        return (named.isEmpty() ? of(name) : named).stream().findFirst();
    }

    // whether a replay has to wait for it
    public boolean needsDownload(RecordingDetails recording) {
        return storage.shared() && storage.copy(recording).isEmpty();
    }

    // on this disk, for a replay. Empty where it is gone
    public Optional<Path> load(RecordingDetails recording) throws IOException {
        return storage.file(recording);
    }

    // how many were found, where there may be more
    public static String count(int found) {
        return found + (found == RecordingStore.MAX_FOUND ? "+" : "");
    }

    // returns the cause where it fails
    public Optional<String> delete(RecordingDetails recording, String by) {
        String name = recording.name().text();
        try {
            storage.delete(recording);
            RookLogger.LOG.info("{} deleted recording {}", by, name);
            return Optional.empty();
        } catch (IOException failure) {
            RookLogger.LOG.warn("Failed to delete recording {}: {}", name, failure.toString());
            return Optional.of(failure.toString());
        }
    }

    private static RecordedPlayer player(List<RecordingDetails> recordings) {
        RecordingDetails newest = recordings.getFirst();
        int manual = (int) recordings.stream().filter(RecordingDetails::manual).count();
        return new RecordedPlayer(newest.player(), newest.uniqueId(), recordings.size(), manual, newest.start());
    }
}
