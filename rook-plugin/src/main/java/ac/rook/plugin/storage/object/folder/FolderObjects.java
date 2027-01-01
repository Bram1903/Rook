/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.folder;

import ac.rook.core.RookLogger;
import ac.rook.core.recording.file.container.FileBytes;
import ac.rook.plugin.storage.object.ObjectInfo;
import ac.rook.plugin.storage.object.ObjectStore;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class FolderObjects implements ObjectStore {

    private static final int MAX_DEPTH = 4;
    private static final Set<StandardOpenOption> REPLACE =
            Set.of(StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);

    private final FolderTree tree;

    public FolderObjects(Path root) {
        this.tree = new FolderTree(root);
    }

    @Override
    public void put(String key, Path file) throws IOException {
        AtomicFiles.write(tree.file(key), temporary -> Files.copy(file, temporary));
    }

    @Override
    public void put(String key, byte[] content) throws IOException {
        AtomicFiles.write(tree.file(key), temporary -> Files.write(temporary, content));
    }

    @Override
    public void move(String key, Path file) throws IOException {
        try {
            AtomicFiles.move(file, tree.file(key));
        } catch (AtomicMoveNotSupportedException unsupported) {
            put(key, file);
            Files.delete(file);
        }
    }

    @Override
    public Optional<byte[]> get(String key) throws IOException {
        Optional<Path> file = tree.present(key);
        if (file.isEmpty()) {
            return Optional.empty();
        }
        try (InputStream in = Files.newInputStream(file.get(), LinkOption.NOFOLLOW_LINKS)) {
            return Optional.of(in.readNBytes(MAX_READ + 1)).filter(content -> content.length <= MAX_READ);
        } catch (NoSuchFileException deletedMeanwhile) {
            return Optional.empty();
        }
    }

    @Override
    public boolean load(String key, Path target, long maxBytes) throws IOException {
        Optional<Path> file = tree.present(key);
        if (file.isEmpty()) {
            return false;
        }
        try (FileChannel from = FileChannel.open(file.get(), StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
                FileChannel to = FileChannel.open(target, REPLACE)) {
            copy(from, to, maxBytes);
            return true;
        } catch (NoSuchFileException deletedMeanwhile) {
            return false;
        }
    }

    @Override
    public Optional<FileBytes> open(String key) throws IOException {
        Optional<Path> file = tree.present(key);
        try {
            return file.isPresent() ? Optional.of(FileBytes.of(file.get())) : Optional.empty();
        } catch (NoSuchFileException deletedMeanwhile) {
            return Optional.empty();
        }
    }

    @Override
    public void delete(String key) throws IOException {
        Path file = tree.file(key);
        Files.deleteIfExists(file);
        deleteEmptyFolders(file.getParent());
    }

    @Override
    public void list(String prefix, Predicate<ObjectInfo> each) throws IOException {
        tree.list(prefix, each);
    }

    @Override
    public List<String> folders(String folder) throws IOException {
        return tree.folders(folder);
    }

    @Override
    public OptionalLong freeBytes() {
        try {
            return OptionalLong.of(
                    Files.getFileStore(Files.createDirectories(tree.root())).getUsableSpace());
        } catch (IOException unknown) {
            return OptionalLong.empty();
        }
    }

    @Override
    public void deleteUnfinished(Instant before) throws IOException {
        try (Stream<Path> files =
                Files.find(tree.root().toRealPath(), MAX_DEPTH, (file, _) -> AtomicFiles.unfinished(file))) {
            for (Path file : files.toList()) {
                if (Files.getLastModifiedTime(file, LinkOption.NOFOLLOW_LINKS)
                        .toInstant()
                        .isBefore(before)) {
                    Files.deleteIfExists(file);
                }
            }
        } catch (NoSuchFileException | UncheckedIOException deletedMeanwhile) {
            RookLogger.LOG.debug("Failed to look for unfinished files: {}", deletedMeanwhile.toString());
        }
    }

    // a new file for somebody else to write and then move, which no list has
    public Path newUnfinished() throws IOException {
        return AtomicFiles.newUnfinished(Files.createDirectories(tree.root()));
    }

    // where the file of a key is, or would be
    public Path path(String key) {
        return tree.path(key);
    }

    public String key(Path file) {
        return tree.key(file);
    }

    // no more than it had at first, since another server may still write to it
    private static void copy(FileChannel from, FileChannel to, long maxBytes) throws IOException {
        long size = from.size();
        if (size > maxBytes) {
            throw new IOException("The file has " + size + " bytes, and not " + maxBytes);
        }
        long at = 0;
        while (at < size) {
            long copied = from.transferTo(at, size - at, to);
            if (copied == 0) {
                throw new IOException("The file was cut off while it was read");
            }
            at += copied;
        }
    }

    private void deleteEmptyFolders(Path from) throws IOException {
        for (Path folder = from; !folder.equals(tree.root()); folder = folder.getParent()) {
            try {
                if (!Files.deleteIfExists(folder)) {
                    return;
                }
            } catch (DirectoryNotEmptyException used) {
                return;
            }
        }
    }
}
