/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.geometry.position;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.vector.Vector3d;

public record BlockPosition(int x, int y, int z) {

    private static final int MAX = 1 << 30; // past every world, with room to count on from

    public BlockPosition offset(int x, int y, int z) {
        return new BlockPosition(this.x + x, this.y + y, this.z + z);
    }

    public BlockPosition relative(Direction direction) {
        return relative(direction, 1);
    }

    public BlockPosition relative(Direction direction, int steps) {
        return new BlockPosition(
                x + direction.stepX() * steps, y + direction.stepY() * steps, z + direction.stepZ() * steps);
    }

    public static BlockPosition containing(double x, double y, double z) {
        return new BlockPosition(floor(x), floor(y), floor(z));
    }

    // the coordinate of the block a point is in
    public static int floor(double coordinate) {
        return Math.clamp((long) Math.floor(coordinate), -MAX, MAX);
    }

    public static int ceil(double coordinate) {
        return Math.clamp((long) Math.ceil(coordinate), -MAX, MAX);
    }

    public BlockPosition above() {
        return relative(Direction.UP);
    }

    public BlockPosition below() {
        return relative(Direction.DOWN);
    }

    public Vector3d center() {
        return Vector3d.of(x + 0.5, y + 0.5, z + 0.5);
    }
}
