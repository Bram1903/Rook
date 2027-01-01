/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.failure;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.util.Locale;
import java.util.stream.Stream;

// why a storage did not take or return a file
public enum StorageFailure {
    // no connection, too slow or an error of its own
    UNREACHABLE,
    FULL,
    // a wrong key, no permission or no such place
    DENIED,
    // this one file, and others may be
    NOT_ACCEPTED;

    public static StorageFailure of(IOException failure) {
        return switch (failure) {
            case StorageException known -> known.failure();
            case AccessDeniedException _ -> DENIED;
            case FileSystemException disk when full(disk.getReason()) -> FULL;
            default -> full(failure.getMessage()) ? FULL : UNREACHABLE;
        };
    }

    // the JDK has no type of its own for it
    private static boolean full(String reason) {
        String text = reason == null ? "" : reason.toLowerCase(Locale.ROOT);
        return Stream.of("no space left", "not enough space", "quota exceeded").anyMatch(text::contains);
    }
}
