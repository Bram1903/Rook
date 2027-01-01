/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.chunk;

import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.protocol.geometry.position.BlockPosition;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

// Bobby, a mod, shows a chunk the server took away until it is sent again. Only those around the player are stored
@RequiredArgsConstructor
final class UnloadedChunks {

    private static final int DISTANCE = 1;

    private final Positions positions;
    private final ObjectArrayList<Chunk> chunks = new ObjectArrayList<>();

    boolean add(Chunk chunk) {
        return isNear(chunk) && chunks.add(chunk);
    }

    void remove(Chunk chunk) {
        chunks.remove(chunk);
    }

    void clear() {
        chunks.clear();
    }

    @Nullable
    Chunk removeFar() {
        for (int index = 0; index < chunks.size(); index++) {
            if (!isNear(chunks.get(index))) {
                return chunks.remove(index);
            }
        }
        return null;
    }

    boolean isNear(Chunk chunk) {
        SentPosition at = positions.current();
        return Math.abs(chunk.x() - (BlockPosition.floor(at.x()) >> 4)) <= DISTANCE
                && Math.abs(chunk.z() - (BlockPosition.floor(at.z()) >> 4)) <= DISTANCE;
    }
}
