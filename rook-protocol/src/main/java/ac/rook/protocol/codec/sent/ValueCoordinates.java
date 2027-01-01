/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.sent;

import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.position.ChunkPosition;
import ac.rook.protocol.geometry.position.SectionPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import org.jspecify.annotations.Nullable;

public final class ValueCoordinates {

    public double of(@Nullable Object value, Axis axis) {
        return switch (value) {
            case null -> 0.0;
            case Vector3d vector -> vector.get(axis);
            case BlockPosition block -> axis.choose(block.x(), block.y(), block.z());
            case SectionPosition section -> axis.choose(section.x(), section.y(), section.z());
            case ChunkPosition chunk -> chunkCoordinate(chunk, axis);
            default ->
                throw new IllegalArgumentException(
                        "No coordinates in " + value.getClass().getName());
        };
    }

    private static int chunkCoordinate(ChunkPosition chunk, Axis axis) {
        if (axis == Axis.Y) {
            throw new IllegalArgumentException("No Y in a chunk position");
        }
        return axis == Axis.X ? chunk.x() : chunk.z();
    }
}
