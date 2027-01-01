/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.writer;

import java.util.concurrent.atomic.AtomicLong;

// how much may wait for the writer, for one recording and for all together. A part is only for the requested ones, so
// they go on when the disk is too slow for all. The last blocks may take more, as a server that stops ends every
// recording at once and their memory is already in use
final class QueuedBytes {

    static final long REQUESTED = 64L << 20;
    static final long AUTOMATIC = REQUESTED / 4 * 3;
    static final long LAST = REQUESTED * 2;
    static final long ONE_RECORDING = REQUESTED / 4;

    private final AtomicLong queued = new AtomicLong();

    boolean add(int bytes, long max) {
        if (queued.addAndGet(bytes) <= max) {
            return true;
        }
        queued.addAndGet(-bytes);
        return false;
    }

    void remove(int bytes) {
        queued.addAndGet(-bytes);
    }
}
