/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.limit;

import java.util.concurrent.TimeUnit;

// how much of a recording the large packets of a client may take. Past it they are left out, and small ones, such as
// movement, are not
public final class LargePacketLimit {

    public static final int SMALL_BYTES = 64;
    public static final int MAX_BYTES = 12 << 20; // in an interval, less than may wait for the writer
    public static final long INTERVAL_NANOS = TimeUnit.MINUTES.toNanos(10);

    private long startNanos = Long.MIN_VALUE;
    private int bytes;

    public boolean takes(int length, long nanos) {
        if (length <= SMALL_BYTES) {
            return true;
        }
        if (startNanos == Long.MIN_VALUE || nanos - startNanos >= INTERVAL_NANOS) {
            startNanos = nanos;
            bytes = 0;
        }
        if (length > MAX_BYTES - bytes) {
            return false;
        }
        bytes += length;
        return true;
    }
}
