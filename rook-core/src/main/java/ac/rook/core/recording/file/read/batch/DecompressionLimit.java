/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.read.batch;

import java.io.IOException;

// how much a reader may decompress of a file, by its size, as a few bytes can name the same payload again and again
final class DecompressionLimit {

    private static final long MAX_RATIO = 1_000;
    private static final long MIN_BYTES = 64L << 20;

    private long left;

    DecompressionLimit(long fileBytes) {
        this.left = MIN_BYTES + fileBytes * MAX_RATIO;
    }

    void take(long bytes) throws IOException {
        left -= bytes;
        if (left < 0) {
            throw new IOException("The recording is too large after decompression");
        }
    }
}
