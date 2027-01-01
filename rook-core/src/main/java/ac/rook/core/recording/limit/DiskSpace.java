/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.limit;

import lombok.Getter;
import org.jspecify.annotations.Nullable;

// a full disk breaks the whole server, so recordings stop long before
public enum DiskSpace {
    ENOUGH(null),
    LOW("less than 5 GiB of free disk"),
    CRITICAL("less than 2 GiB of free disk");

    private static final long LOW_BYTES = 5L << 30;
    private static final long CRITICAL_BYTES = 2L << 30;

    @Getter
    private final @Nullable String reason;

    DiskSpace(@Nullable String reason) {
        this.reason = reason;
    }

    public static DiskSpace of(long freeBytes) {
        if (freeBytes < CRITICAL_BYTES) {
            return CRITICAL;
        }
        return freeBytes < LOW_BYTES ? LOW : ENOUGH;
    }
}
