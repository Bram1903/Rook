/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.level;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.packet.LastPackets;
import ac.rook.core.replay.world.packet.LastPacketsMap;
import ac.rook.protocol.geometry.position.ChunkPosition;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

// a client moves what a piston pushes by itself, so the last push into a chunk is part of what it has
public record RecordedChunks(
        LastPackets center, LastPacketsMap<ChunkPosition> loaded, LastPacketsMap<ChunkPosition> pushes) {

    public RecordedChunks() {
        this(new LastPackets(), new LastPacketsMap<>(), new LastPacketsMap<>());
    }

    // without the pushes, which are over once their blocks were sent
    public Collection<PacketPlace> places() {
        List<PacketPlace> places = new ArrayList<>(center.places());
        places.addAll(loaded.places());
        return places;
    }

    long memory() {
        return center.memory() + loaded.memory() + pushes.memory();
    }

    // with it, so at most nine
    public int loadedAround(ChunkPosition chunk) {
        int count = 0;
        for (int x = chunk.x() - 1; x <= chunk.x() + 1; x++) {
            for (int z = chunk.z() - 1; z <= chunk.z() + 1; z++) {
                count += loaded.contains(new ChunkPosition(x, z)) ? 1 : 0;
            }
        }
        return count;
    }

    public RecordedChunks changedSince(RecordedChunks earlier) {
        return new RecordedChunks(center, loaded.filter(chunk -> !sameIn(earlier, chunk)), pushes);
    }

    public void clear() {
        center.clear();
        loaded.clear();
        pushes.clear();
    }

    public RecordedChunks copy() {
        return new RecordedChunks(center.copy(), loaded.copy(), pushes.copy());
    }

    private boolean sameIn(RecordedChunks earlier, ChunkPosition chunk) {
        return loaded.get(chunk).equals(earlier.loaded.get(chunk))
                && pushes.get(chunk).equals(earlier.pushes.get(chunk));
    }
}
