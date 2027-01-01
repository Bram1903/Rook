/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.geometry.position;

public record ChunkPosition(int x, int z) {
    public static ChunkPosition containing(BlockPosition block) {
        return new ChunkPosition(block.x() >> 4, block.z() >> 4);
    }
}
