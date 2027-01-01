/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.layout;

import ac.rook.core.RookLogger;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.limit.DiskSpace;
import ac.rook.core.recording.limit.SessionLimit;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.storage.RecordingQuery;
import ac.rook.plugin.recording.storage.RecordingStore;
import ac.rook.plugin.recording.storage.layout.cleanup.ExpiredDays;
import ac.rook.plugin.recording.storage.layout.cleanup.WeeklyCheck;
import ac.rook.plugin.recording.storage.layout.file.DetailsFiles;
import ac.rook.plugin.recording.storage.layout.file.RecordingKeys;
import ac.rook.plugin.recording.storage.layout.search.RecordingSearch;
import ac.rook.plugin.storage.object.ObjectStore;
import ac.rook.plugin.text.FileSize;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.ObjLongConsumer;

// the recordings of a folder or a bucket. A recording is there once its file is, and the rest only helps to find it
public final class ObjectRecordingStore implements RecordingStore {

    private static final byte[] NOTHING = {};
    // one ends soon after it reaches the limit
    private static final long MAX_BYTES = 2 * SessionLimit.MAX_BYTES;

    private final ObjectStore objects;
    private final DetailsFiles details;
    private final RecordingSearch search;
    private final ExpiredDays expired;
    private final WeeklyCheck weekly;

    public ObjectRecordingStore(ObjectStore objects, RecordingReader reader) {
        this.objects = objects;
        this.details = new DetailsFiles(objects, reader);
        this.search = new RecordingSearch(objects, details);
        this.expired = new ExpiredDays(objects, details);
        this.weekly = new WeeklyCheck(objects, details);
    }

    @Override
    public void save(RecordingDetails saved, Path file) throws IOException {
        objects.put(RecordingKeys.file(saved.id()), file);
        index(saved);
    }

    // as save, and the file is gone after it
    public void move(RecordingDetails saved, Path file) throws IOException {
        objects.move(RecordingKeys.file(saved.id()), file);
        try {
            index(saved);
        } catch (IOException failure) { // the weekly check makes it again
            RookLogger.LOG.warn(
                    "Failed to write the details of recording {}: {}",
                    saved.name().text(),
                    failure.toString());
        }
    }

    @Override
    public List<RecordingDetails> find(RecordingQuery query) throws IOException {
        return search.find(query);
    }

    @Override
    public boolean load(RecordingDetails recording, Path target) throws IOException {
        // the size is what the details say, which somebody may have changed
        if (recording.bytes() < 0 || recording.bytes() > MAX_BYTES) {
            throw new IOException("The recording is too large");
        }
        if (objects.load(RecordingKeys.file(recording.id()), target, recording.bytes())) {
            return true;
        }
        details.delete(recording.id());
        return false;
    }

    @Override
    public void delete(RecordingDetails recording) throws IOException {
        delete(recording.id());
    }

    // the file first: details without one are deleted later, and a file without them is found again
    public void delete(RecordingId recording) throws IOException {
        objects.delete(RecordingKeys.file(recording));
        details.delete(recording);
    }

    // each with its size
    public void listAutomatic(ObjLongConsumer<RecordingId> each) throws IOException {
        objects.list(RecordingKeys.players(RecordingKind.AUTOMATIC), object -> {
            RecordingKeys.recording(object.key()).ifPresent(recording -> each.accept(recording, object.bytes()));
            return true;
        });
    }

    @Override
    public void check() throws IOException {
        String key = "test/" + UUID.randomUUID();
        objects.put(key, NOTHING);
        List<String> listed = new ArrayList<>();
        objects.list(key, object -> listed.add(object.key()));
        boolean read = objects.get(key).isPresent();
        objects.delete(key);
        if (!read || !listed.contains(key)) {
            throw new IOException("The file is missing after it was stored");
        }
    }

    @Override
    public void cleanUp(Instant now, int days) throws IOException {
        int deleted = days == 0 ? 0 : expired.deleteBefore(now.minus(Duration.ofDays(days)));
        if (deleted > 0) {
            RookLogger.LOG.info("Deleted {} recordings older than {} days", deleted, days);
        }
        weekly.run(now);
        OptionalLong free = objects.freeBytes();
        if (free.isPresent() && DiskSpace.of(free.getAsLong()) != DiskSpace.ENOUGH) {
            RookLogger.LOG.warn("The recording storage is almost full: {} MiB left", FileSize.text(free.getAsLong()));
        }
    }

    private void index(RecordingDetails saved) throws IOException {
        details.write(saved);
        objects.put(RecordingKeys.name(saved.player(), saved.uniqueId()), NOTHING);
    }
}
