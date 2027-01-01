/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.update;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import org.jspecify.annotations.Nullable;

final class SeparatingSide {

    private static final Direction[] SIDES = Direction.values();
    private static final double MARGIN = 0.01;

    private final EntityUpdates updates;
    private final Runnable listener;
    private @Nullable Direction side;
    private double limit;

    SeparatingSide(EntityUpdates updates, Runnable listener) {
        this.updates = updates;
        this.listener = listener;
    }

    boolean find(AxisAlignedBox box, double sideways, double below, double above) {
        side = null;
        for (Direction each : SIDES) {
            double grown = switch (each) {
                case UP -> below;
                case DOWN -> above;
                default -> sideways;
            };
            if (isClear(each, face(box, each), grown)) {
                side = each;
                return true;
            }
        }
        return false;
    }

    private boolean isClear(Direction side, double face, double grown) {
        boolean positive = side.stepX() + side.stepY() + side.stepZ() > 0;
        limit = positive ? face + grown + MARGIN : face - grown - MARGIN;
        // PossiblePosition.meets subtracts the growth again, which may round to the other side
        boolean exact = positive ? limit - grown >= face : limit + grown <= face;
        return exact && isBeyond(side, limit);
    }

    private boolean isBeyond(Direction side, double limit) {
        PossiblePosition bounds = updates.bounds();
        return switch (side) {
            case EAST -> bounds.minX() >= limit;
            case WEST -> bounds.maxX() <= limit;
            case UP -> bounds.minY() >= limit;
            case DOWN -> bounds.maxY() <= limit;
            case SOUTH -> bounds.minZ() >= limit;
            case NORTH -> bounds.maxZ() <= limit;
        };
    }

    void boundsChanged() {
        if (side != null && !isBeyond(side, limit)) {
            listener.run();
        }
    }

    private static double face(AxisAlignedBox box, Direction side) {
        return switch (side) {
            case EAST -> box.maxX();
            case WEST -> box.minX();
            case UP -> box.maxY();
            case DOWN -> box.minY();
            case SOUTH -> box.maxZ();
            case NORTH -> box.minZ();
        };
    }
}
