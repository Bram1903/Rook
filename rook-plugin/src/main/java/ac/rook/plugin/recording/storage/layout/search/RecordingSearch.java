/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.layout.search;

import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.recording.storage.RecordingQuery;
import ac.rook.plugin.recording.storage.RecordingStore;
import ac.rook.plugin.recording.storage.layout.file.DetailsFiles;
import ac.rook.plugin.recording.storage.layout.file.RecordingKeys;
import ac.rook.plugin.storage.object.ObjectStore;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// finds recordings by listing no more than what the query is about
public final class RecordingSearch {

    private final ObjectStore objects;
    private final DetailsFiles details;
    private final NewestRecordings newest;

    public RecordingSearch(ObjectStore objects, DetailsFiles details) {
        this.objects = objects;
        this.details = details;
        this.newest = new NewestRecordings(objects);
    }

    public List<RecordingDetails> find(RecordingQuery query) throws IOException {
        return switch (query) {
            case RecordingQuery.OfPlayer(UUID uniqueId) -> read(ofPlayers(List.of(uniqueId)));
            case RecordingQuery.OfName(String player) -> read(ofPlayers(playersNamed(player)));
            case RecordingQuery.Named(String recording) -> {
                Optional<RecordingName> name = RecordingName.of(recording);
                yield name.isPresent() ? named(name.get()) : List.of();
            }
            case RecordingQuery.Newest() -> newest();
        };
    }

    private List<UUID> playersNamed(String player) throws IOException {
        List<UUID> players = new ArrayList<>();
        objects.list(RecordingKeys.name(player), object -> {
            RecordingKeys.uniqueId(object.name()).ifPresent(players::add);
            return players.size() < RecordingStore.MAX_FOUND;
        });
        return players;
    }

    private List<RecordingId> ofPlayers(List<UUID> players) throws IOException {
        List<RecordingId> found = new ArrayList<>();
        for (UUID player : players) {
            for (RecordingKind kind : RecordingKind.values()) {
                objects.list(RecordingKeys.player(kind, player), object -> {
                    RecordingKeys.recording(object.key()).ifPresent(found::add);
                    return true;
                });
            }
        }
        found.sort(
                Comparator.comparing((RecordingId each) -> each.name().text()).reversed());
        return found.size() > RecordingStore.MAX_FOUND ? found.subList(0, RecordingStore.MAX_FOUND) : found;
    }

    private List<RecordingDetails> read(List<RecordingId> recordings) throws IOException {
        return ParallelReads.of(recordings, details::readOrRestore);
    }

    // through its player where the details are missing
    private List<RecordingDetails> named(RecordingName name) throws IOException {
        for (RecordingKind kind : RecordingKind.values()) {
            Optional<RecordingDetails> read = details.read(kind, name);
            if (read.isPresent()) {
                return List.of(read.get());
            }
        }
        return read(ofPlayers(playersNamed(name.player())).stream()
                .filter(recording -> recording.name().equals(name))
                .toList());
    }

    private List<RecordingDetails> newest() throws IOException {
        return ParallelReads.of(
                newest.find(RecordingStore.MAX_FOUND), found -> details.read(found.kind(), found.name()));
    }
}
