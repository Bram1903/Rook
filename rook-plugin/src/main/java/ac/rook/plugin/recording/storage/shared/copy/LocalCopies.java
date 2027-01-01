/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.shared.copy;

import ac.rook.core.recording.limit.DiskSpace;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.storage.layout.file.RecordingKeys;
import ac.rook.plugin.storage.object.ObjectInfo;
import ac.rook.plugin.storage.object.folder.FolderObjects;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.stream.Stream;

// the files of this server: those to upload, which stay for a replay or a webhook, and those that were downloaded
public final class LocalCopies {

    // a mark says that the storage has a file. Without one it is stored once more, which does no harm
    private static final String STORED = ".stored";
    // and this one that no plugin has heard of it, since the server stopped
    private static final String UNREPORTED = ".unreported";
    private static final Duration MIN_UNUSED = Duration.ofMinutes(10);
    private static final Duration MAX_UNUSED = Duration.ofDays(7);
    private static final byte[] NOTHING = {};

    private final FolderObjects uploads;
    private final FolderObjects downloads;

    public LocalCopies(Path work) {
        this.uploads = new FolderObjects(work.resolve("uploads"));
        this.downloads = new FolderObjects(work.resolve("downloads"));
    }

    public Path add(RecordingId recording, Path file) throws IOException {
        uploads.move(RecordingKeys.file(recording), file);
        return upload(recording);
    }

    public Path upload(RecordingId recording) {
        return uploads.path(RecordingKeys.file(recording));
    }

    // what the storage does not have yet
    public List<RecordingId> waiting() throws IOException {
        List<RecordingId> waiting = new ArrayList<>();
        uploads.list("", object -> {
            RecordingKeys.recording(object.key())
                    .filter(recording -> !stored(recording))
                    .ifPresent(waiting::add);
            return true;
        });
        return waiting;
    }

    public void markStored(RecordingId recording) throws IOException {
        uploads.put(mark(recording, STORED), NOTHING);
    }

    public List<RecordingId> unreported() throws IOException {
        List<RecordingId> unreported = new ArrayList<>();
        uploads.list("", object -> {
            if (object.key().endsWith(UNREPORTED)) {
                RecordingKeys.recording(object.key().replace(UNREPORTED, "")).ifPresent(unreported::add);
            }
            return true;
        });
        return unreported;
    }

    public void markUnreported(RecordingId recording) throws IOException {
        uploads.put(mark(recording, UNREPORTED), NOTHING);
    }

    public void markReported(RecordingId recording) throws IOException {
        uploads.delete(mark(recording, UNREPORTED));
    }

    public Optional<Path> find(RecordingId recording) {
        return Stream.of(upload(recording), download(recording))
                .filter(Files::exists)
                .findFirst();
    }

    // as find, and it stays for a while
    Optional<Path> use(RecordingId recording) throws IOException {
        Optional<Path> found = find(recording);
        if (found.isPresent()) {
            Files.setLastModifiedTime(found.get(), FileTime.from(Instant.now()));
        }
        return found;
    }

    // an empty place to download that many bytes to, which never fills the disk
    Path newDownload(long bytes) throws IOException {
        OptionalLong free = downloads.freeBytes();
        if (free.isPresent() && DiskSpace.of(free.getAsLong() - bytes) == DiskSpace.CRITICAL) {
            throw new IOException("this server has " + DiskSpace.CRITICAL.reason());
        }
        return downloads.newUnfinished();
    }

    Path addDownload(RecordingId recording, Path file) throws IOException {
        downloads.move(RecordingKeys.file(recording), file);
        return download(recording);
    }

    public void delete(RecordingId recording) throws IOException {
        uploads.delete(RecordingKeys.file(recording));
        uploads.delete(mark(recording, STORED));
        uploads.delete(mark(recording, UNREPORTED));
        downloads.delete(RecordingKeys.file(recording));
    }

    // the storage has them, and nobody watched them for days
    public void deleteUnused(Instant now) throws IOException {
        for (Copy copy : copies()) {
            if (copy.stored() && copy.file().modified().isBefore(now.minus(MAX_UNUSED))) {
                delete(copy.recording());
            }
        }
        uploads.deleteUnfinished(now.minus(MAX_UNUSED));
        downloads.deleteUnfinished(now.minus(MAX_UNUSED));
    }

    // returns those that were deleted before the storage had them. What is in use goes later, so it does not count
    public List<RecordingId> deleteAbove(long maxBytes, Instant now) throws IOException {
        List<Copy> copies = copies();
        copies.removeIf(copy -> copy.stored() && copy.file().modified().isAfter(now.minus(MIN_UNUSED)));
        long total = copies.stream().mapToLong(copy -> copy.file().bytes()).sum();
        List<RecordingId> deleted = new ArrayList<>();
        for (Copy copy : copies) {
            if (total <= maxBytes) {
                break;
            }
            delete(copy.recording());
            total -= copy.file().bytes();
            if (!copy.stored()) {
                deleted.add(copy.recording());
            }
        }
        return deleted;
    }

    // the one to delete first at the front
    private List<Copy> copies() throws IOException {
        List<Copy> copies = new ArrayList<>();
        uploads.list("", object -> collect(object, false, copies));
        downloads.list("", object -> collect(object, true, copies));
        copies.sort(Comparator.comparing((Copy copy) -> !copy.stored())
                .thenComparing(copy -> copy.recording().manual())
                .thenComparing(copy -> copy.recording().evidence())
                .thenComparing(copy -> copy.file().modified()));
        return copies;
    }

    private boolean collect(ObjectInfo object, boolean downloaded, List<Copy> into) {
        RecordingKeys.recording(object.key())
                .ifPresent(recording -> into.add(new Copy(recording, object, downloaded || stored(recording))));
        return true;
    }

    private Path download(RecordingId recording) {
        return downloads.path(RecordingKeys.file(recording));
    }

    private boolean stored(RecordingId recording) {
        return Files.exists(uploads.path(mark(recording, STORED)));
    }

    private static String mark(RecordingId recording, String mark) {
        return RecordingKeys.file(recording) + mark;
    }

    private record Copy(RecordingId recording, ObjectInfo file, boolean stored) {}
}
