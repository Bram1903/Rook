/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class BlockHitResult {
    private final BlockPosition position;
    private final Direction direction;
    private final Vector3f cursorPosition;
    private final boolean inside;
    private final boolean worldBorderHit;

    private BlockHitResult(
            BlockPosition position,
            Direction direction,
            Vector3f cursorPosition,
            boolean inside,
            boolean worldBorderHit) {
        this.position = Objects.requireNonNull(position);
        this.direction = Objects.requireNonNull(direction);
        this.cursorPosition = Objects.requireNonNull(cursorPosition);
        this.inside = inside;
        this.worldBorderHit = worldBorderHit;
    }

    public static BlockHitResult of(BlockPosition position, Direction direction, Vector3f cursorPosition) {
        return new BlockHitResult(position, direction, cursorPosition, false, false);
    }

    public BlockPosition position() {
        return position;
    }

    public Direction direction() {
        return direction;
    }

    public Vector3f cursorPosition() {
        return cursorPosition;
    }

    public boolean inside() {
        return inside;
    }

    public boolean worldBorderHit() {
        return worldBorderHit;
    }

    public BlockHitResult withInside(boolean inside) {
        return new BlockHitResult(position, direction, cursorPosition, inside, worldBorderHit);
    }

    public BlockHitResult withWorldBorderHit(boolean worldBorderHit) {
        return new BlockHitResult(position, direction, cursorPosition, inside, worldBorderHit);
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof BlockHitResult hit
                && hit.position.equals(position)
                && hit.direction == direction
                && hit.cursorPosition.equals(cursorPosition)
                && hit.inside == inside
                && hit.worldBorderHit == worldBorderHit;
    }

    @Override
    public int hashCode() {
        return Objects.hash(position, direction, cursorPosition, inside, worldBorderHit);
    }

    @Override
    public String toString() {
        return "BlockHitResult[" + position + ", " + direction + ", " + cursorPosition + ", inside=" + inside
                + ", worldBorderHit=" + worldBorderHit + "]";
    }
}
