/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object;

import ac.rook.core.recording.file.container.FileBytes;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Predicate;

// files under a key, such as those of a folder or a bucket. Every call may block, and a file is there whole or not at
// all
public interface ObjectStore {

    // the most of a file that is read into memory, since anybody with access may have put it there
    int MAX_READ = 1 << 20;

    // replaces the one that is there
    void put(String key, Path file) throws IOException;

    void put(String key, byte[] content) throws IOException;

    // as put, and the file is gone after it
    void move(String key, Path file) throws IOException;

    // empty where there is none, or where it has more than MAX_READ bytes
    Optional<byte[]> get(String key) throws IOException;

    // replaces what is in the target, and fails where it has more than that many bytes. False where there is none
    boolean load(String key, Path target, long maxBytes) throws IOException;

    // to read parts of it. Empty where there is none
    Optional<FileBytes> open(String key) throws IOException;

    // nothing where there is none
    void delete(String key) throws IOException;

    // in the order of their keys within a folder, until the predicate returns false
    void list(String prefix, Predicate<ObjectInfo> each) throws IOException;

    // the names of the folders right in this one, in their order
    List<String> folders(String folder) throws IOException;

    // what a server that crashed did not finish writing
    default void deleteUnfinished(Instant before) throws IOException {}

    // empty where the storage does not say
    default OptionalLong freeBytes() throws IOException {
        return OptionalLong.empty();
    }
}
