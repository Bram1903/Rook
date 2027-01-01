/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.folder;

import ac.rook.plugin.storage.object.ObjectInfo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

// the files below a folder and their keys. It never goes through a link or opens a pipe, since a link could
// lead anywhere on this server and whoever writes to a shared folder can make one
final class FolderTree {

    private final Path root;

    FolderTree(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    Path root() {
        return root;
    }

    // where the file of a key is, or would be
    Path path(String key) {
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root)) {
            throw new IllegalArgumentException("Not in the folder: " + key);
        }
        return path;
    }

    // as path, for whatever reads or changes it. The folder itself may be a link
    Path file(String key) throws IOException {
        Path path = path(key);
        for (Path part = path; !part.equals(root); part = part.getParent()) {
            if (Files.isSymbolicLink(part)) {
                throw new IOException(part + " is a symbolic link, which is not supported");
            }
        }
        return path;
    }

    // empty where there is none to read
    Optional<Path> present(String key) throws IOException {
        return Optional.of(file(key)).filter(file -> Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS));
    }

    String key(Path file) {
        return root.relativize(file.toAbsolutePath().normalize()).toString().replace('\\', '/');
    }

    List<String> folders(String folder) throws IOException {
        return children(file(folder)).stream()
                .filter(found -> Files.isDirectory(found, LinkOption.NOFOLLOW_LINKS))
                .map(found -> found.getFileName().toString())
                .toList();
    }

    void list(String prefix, Predicate<ObjectInfo> each) throws IOException {
        int name = prefix.lastIndexOf('/') + 1;
        listFolder(file(prefix.substring(0, name)), prefix.substring(name), each);
    }

    // false once the predicate wants no more
    private boolean listFolder(Path folder, String start, Predicate<ObjectInfo> each) throws IOException {
        for (Path child : children(folder)) {
            boolean listed = child.getFileName().toString().startsWith(start) && !AtomicFiles.unfinished(child);
            if (listed && !list(child, each)) {
                return false;
            }
        }
        return true;
    }

    private boolean list(Path child, Predicate<ObjectInfo> each) throws IOException {
        BasicFileAttributes found;
        try {
            found = Files.readAttributes(child, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        } catch (NoSuchFileException deletedMeanwhile) {
            return true;
        }
        if (found.isDirectory()) {
            return listFolder(child, "", each);
        }
        return !found.isRegularFile()
                || each.test(new ObjectInfo(
                        key(child), found.size(), found.lastModifiedTime().toInstant()));
    }

    private static List<Path> children(Path folder) throws IOException {
        try (Stream<Path> children = Files.list(folder)) {
            return children.sorted().toList();
        } catch (NoSuchFileException missing) {
            return List.of();
        }
    }
}
