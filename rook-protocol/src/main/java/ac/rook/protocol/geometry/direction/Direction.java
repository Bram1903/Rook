/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.geometry.direction;

public enum Direction {
    DOWN(Axis.Y, AxisDirection.NEGATIVE, 0, -1, 0),
    UP(Axis.Y, AxisDirection.POSITIVE, 0, 1, 0),
    NORTH(Axis.Z, AxisDirection.NEGATIVE, 0, 0, -1),
    SOUTH(Axis.Z, AxisDirection.POSITIVE, 0, 0, 1),
    WEST(Axis.X, AxisDirection.NEGATIVE, -1, 0, 0),
    EAST(Axis.X, AxisDirection.POSITIVE, 1, 0, 0);

    private final Axis axis;
    private final int stepX;
    private final int stepY;
    private final int stepZ;

    Direction(Axis axis, AxisDirection axisDirection, int stepX, int stepY, int stepZ) {
        this.axis = axis;
        this.stepX = stepX;
        this.stepY = stepY;
        this.stepZ = stepZ;
    }

    public Axis axis() {
        return axis;
    }

    public Direction opposite() {
        return switch (this) {
            case DOWN -> UP;
            case UP -> DOWN;
            case NORTH -> SOUTH;
            case SOUTH -> NORTH;
            case WEST -> EAST;
            case EAST -> WEST;
        };
    }

    public Direction counterClockwise() {
        return switch (this) {
            case NORTH -> WEST;
            case WEST -> SOUTH;
            case SOUTH -> EAST;
            case EAST -> NORTH;
            case UP, DOWN -> throw new IllegalStateException("No counterclockwise turn of " + this);
        };
    }

    public int stepX() {
        return stepX;
    }

    public int stepY() {
        return stepY;
    }

    public int stepZ() {
        return stepZ;
    }

    public boolean isVertical() {
        return axis.isVertical();
    }
}
