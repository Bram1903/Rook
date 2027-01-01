/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object;

import java.time.Duration;

// how long a file may take on its way. A larger one may take longer, also over a slow connection
public final class TransferTimeout {

    private static final Duration MIN = Duration.ofSeconds(30);
    private static final long MIN_BYTES_PER_SECOND = 128 << 10;

    private TransferTimeout() {}

    public static Duration of(long bytes) {
        return MIN.plusSeconds(bytes / MIN_BYTES_PER_SECOND);
    }
}
