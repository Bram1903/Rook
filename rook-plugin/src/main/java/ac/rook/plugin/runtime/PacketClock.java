/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.runtime;

// the clock and the step by which RookProtocol times every packet on Paper
public final class PacketClock {

    public static final long STEP_NANOS = 1_000;

    private PacketClock() {}

    public static long nanos() {
        long nanos = System.nanoTime();
        return nanos - Math.floorMod(nanos, STEP_NANOS);
    }
}
