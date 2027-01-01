/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording;

import java.io.IOException;

// how much of a recording a replay has in memory, as a crafted one can unfold to more than the server has
public final class MemoryLimit {

    private final long maxBytes;
    private long bytes;

    public MemoryLimit(long maxBytes) {
        this.maxBytes = maxBytes;
    }

    public void add(long more) throws IOException {
        bytes += more;
        if (bytes > maxBytes) {
            throw new IOException("The recording needs too much memory for a replay");
        }
    }
}
