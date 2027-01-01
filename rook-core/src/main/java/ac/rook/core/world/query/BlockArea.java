/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.query;

import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;

public final class BlockArea {

    private static final double MAX_BLOCKS = 4_096.0;
    private static final long MAX_CHUNKS = 64;

    private BlockArea() {}

    // also true for NaN
    public static boolean tooLarge(AxisAlignedBox box) {
        return !(blocks(box) <= MAX_BLOCKS) || tooManyChunks(box);
    }

    public static boolean tooManyChunks(int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
        return (maxChunkX - minChunkX + 1L) * (maxChunkZ - minChunkZ + 1L) > MAX_CHUNKS;
    }

    static boolean tooManyChunks(AxisAlignedBox box) {
        return tooManyChunks(chunk(box.minX()), chunk(box.minZ()), chunk(box.maxX()), chunk(box.maxZ()));
    }

    private static int chunk(double edge) {
        return BlockPosition.floor(edge) >> 4;
    }

    static double blocks(AxisAlignedBox box) {
        return blocks(box.minX(), box.maxX()) * blocks(box.minY(), box.maxY()) * blocks(box.minZ(), box.maxZ());
    }

    private static double blocks(double min, double max) {
        return Math.floor(max) - Math.floor(min) + 1.0;
    }
}
