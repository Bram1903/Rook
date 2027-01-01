/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.layout.file;

import ac.rook.core.RookLogger;
import ac.rook.core.recording.file.container.DamagedRecordingException;
import ac.rook.core.recording.file.container.FileBytes;
import ac.rook.core.recording.file.container.UnsupportedRecordingException;
import ac.rook.core.recording.file.read.RecordingEnds;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.plugin.recording.details.DetailsJson;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.storage.object.ObjectStore;

import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

// the details beside the recordings. The recording has all of them itself, so a missing one is written again from it
public final class DetailsFiles {

    private static final int MAX_CACHED = 4096;

    private final ObjectStore objects;
    private final RecordingReader reader;
    private final Map<String, RecordingDetails> cached = Collections.synchronizedMap(new LinkedHashMap<>() {

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, RecordingDetails> eldest) {
            return size() > MAX_CACHED;
        }
    });

    public DetailsFiles(ObjectStore objects, RecordingReader reader) {
        this.objects = objects;
        this.reader = reader;
    }

    public void write(RecordingDetails details) throws IOException {
        String key = key(details.id());
        objects.put(key, DetailsJson.write(details));
        cached.put(key, details);
    }

    public void delete(RecordingId recording) throws IOException {
        delete(key(recording));
    }

    public void delete(String key) throws IOException {
        cached.remove(key);
        objects.delete(key);
    }

    // empty where they are missing or damaged
    public Optional<RecordingDetails> read(RecordingKind kind, RecordingName name) throws IOException {
        String key = RecordingKeys.details(kind, name);
        RecordingDetails found = cached.get(key);
        if (found != null) {
            return Optional.of(found);
        }
        Optional<RecordingDetails> read = objects.get(key).flatMap(written -> DetailsJson.read(name, kind, written));
        read.ifPresent(details -> cached.put(key, details));
        return read;
    }

    // empty where the recording is gone
    public Optional<RecordingDetails> readOrRestore(RecordingId recording) throws IOException {
        Optional<RecordingDetails> read = read(recording.kind(), recording.name());
        return read.isPresent() ? read : restore(recording);
    }

    // a read that fails is no damage, and nothing is written after it
    private Optional<RecordingDetails> restore(RecordingId recording) throws IOException {
        Optional<FileBytes> file = objects.open(RecordingKeys.file(recording));
        if (file.isEmpty()) {
            return Optional.empty();
        }
        long bytes = file.get().size();
        RecordingDetails restored;
        try {
            restored = RecordingDetails.of(recording, bytes, reader.ends(file.get()));
        } catch (UnsupportedRecordingException unsupported) {
            // a server with that version restores all of them
            return Optional.of(RecordingDetails.of(recording, bytes, RecordingEnds.NONE));
        } catch (DamagedRecordingException | RuntimeException damaged) {
            restored = RecordingDetails.of(recording, bytes, RecordingEnds.NONE);
        }
        write(restored);
        RookLogger.LOG.debug(
                "Restored the details of recording {}", recording.name().text());
        return Optional.of(restored);
    }

    private static String key(RecordingId recording) {
        return RecordingKeys.details(recording.kind(), recording.name());
    }
}
