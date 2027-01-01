/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world;

import ac.rook.core.replay.recording.MemoryLimit;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.protocol.packet.type.Phase;

import java.io.IOException;

final class WorldLimit {

    private static final long MAX_WORLD_BYTES = 256L << 20;
    // of the packets, as the registries read from them take several times that
    private static final long MAX_CONFIGURATION_BYTES = 16L << 20;
    private static final int CHECK_BYTES = 1 << 20;

    private final RecordedWorld world;
    private final MemoryLimit configuration = new MemoryLimit(MAX_CONFIGURATION_BYTES);
    private int uncheckedBytes;

    WorldLimit(RecordedWorld world) {
        this.world = world;
    }

    void onPacket(RecordedPacket packet) throws IOException {
        if (packet.type().phase().equals(Phase.CONFIGURATION)) {
            configuration.add(packet.memory());
        }
        uncheckedBytes += packet.bytes().length;
        if (uncheckedBytes >= CHECK_BYTES) {
            uncheckedBytes = 0;
            new MemoryLimit(MAX_WORLD_BYTES).add(world.memory());
        }
    }
}
