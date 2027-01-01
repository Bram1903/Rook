/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.time;

// in steps of a microsecond, below which a time is noise that makes a recording larger
public final class SystemTime implements TimeSource {
    private static final long MICROSECOND = 1_000;

    @Override
    public long nanos() {
        long nanos = System.nanoTime();
        return nanos - Math.floorMod(nanos, MICROSECOND);
    }
}
