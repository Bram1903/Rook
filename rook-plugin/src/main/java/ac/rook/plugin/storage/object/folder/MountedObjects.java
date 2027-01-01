/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.folder;

import ac.rook.core.recording.file.container.FileBytes;
import ac.rook.plugin.storage.object.ObjectInfo;
import ac.rook.plugin.storage.object.ObjectStore;
import ac.rook.plugin.storage.object.TransferTimeout;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Predicate;

// a folder that several servers share, such as a mount
public final class MountedObjects implements ObjectStore {

    private final FolderObjects objects;
    private final MountCalls calls;

    public MountedObjects(Path root) {
        this.objects = new FolderObjects(root);
        this.calls = new MountCalls(root);
    }

    @Override
    public void put(String key, Path file) throws IOException {
        calls.run(TransferTimeout.of(Files.size(file)), () -> objects.put(key, file));
    }

    @Override
    public void put(String key, byte[] content) throws IOException {
        calls.run(TransferTimeout.of(content.length), () -> objects.put(key, content));
    }

    @Override
    public void move(String key, Path file) throws IOException {
        calls.run(TransferTimeout.of(Files.size(file)), () -> objects.move(key, file));
    }

    @Override
    public Optional<byte[]> get(String key) throws IOException {
        return calls.call(TransferTimeout.of(0), () -> objects.get(key));
    }

    @Override
    public boolean load(String key, Path target, long maxBytes) throws IOException {
        return calls.call(TransferTimeout.of(maxBytes), () -> objects.load(key, target, maxBytes));
    }

    @Override
    public Optional<FileBytes> open(String key) throws IOException {
        return calls.call(TransferTimeout.of(0), () -> objects.open(key)).map(bytes -> new MountedBytes(calls, bytes));
    }

    @Override
    public void delete(String key) throws IOException {
        calls.run(TransferTimeout.of(0), () -> objects.delete(key));
    }

    // a list may be long, so it only ends where nothing arrives any more
    @Override
    public void list(String prefix, Predicate<ObjectInfo> each) throws IOException {
        calls.runCounting(
                TransferTimeout.of(0),
                listed -> objects.list(prefix, object -> {
                    listed.incrementAndGet();
                    return each.test(object);
                }));
    }

    @Override
    public List<String> folders(String folder) throws IOException {
        return calls.call(TransferTimeout.of(0), () -> objects.folders(folder));
    }

    @Override
    public OptionalLong freeBytes() throws IOException {
        return calls.call(TransferTimeout.of(0), objects::freeBytes);
    }

    // goes through every file, however long it takes
    @Override
    public void deleteUnfinished(Instant before) throws IOException {
        calls.run(Duration.ofHours(1), () -> objects.deleteUnfinished(before));
    }
}
