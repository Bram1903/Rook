/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.row;

import ac.rook.protocol.packet.type.PacketType;

import java.util.HashMap;
import java.util.Map;

final class LargePackets {
    private static final int LARGE_BYTES = 4096;

    private final Map<PacketType<?>, Long> bytes = new HashMap<>();

    void count(PacketType<?> type, int length) {
        if (length >= LARGE_BYTES) {
            bytes.merge(type, (long) length, Long::sum);
        }
    }

    String largest() {
        return bytes.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(most -> most.getKey() + " with " + (most.getValue() >> 20) + " MiB")
                .orElse("small packets");
    }
}
