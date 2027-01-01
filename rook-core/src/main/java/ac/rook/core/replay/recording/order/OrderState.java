/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording.order;

import ac.rook.core.replay.recording.entry.PacketPlace;

import java.util.SortedSet;

// a ClientOrder between two packets, to go on from there later
public record OrderState(
        long nanos, SortedSet<PacketPlace> handled, SortedSet<PacketPlace> inFlight, PacketPlace next) {

    private static final int PLACE_BYTES = 128;

    public long memory() {
        return (long) PLACE_BYTES * (handled.size() + inFlight.size());
    }
}
