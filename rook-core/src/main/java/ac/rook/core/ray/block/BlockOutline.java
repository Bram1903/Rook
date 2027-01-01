/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.ray.block;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.ray.Ray;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.moving.MovingBlocks;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;

import java.util.Set;

public final class BlockOutline {

    private static final Set<BlockType> FULL_INTERACTION_SHAPES = // BlockBehaviour.getInteractionShape
            Set.of(BlockType.COMPOSTER, BlockType.SCAFFOLDING);

    private final OutlineBoxes boxes;

    public BlockOutline(MovingBlocks moving) {
        this.boxes = new OutlineBoxes(moving);
    }

    // BlockGetter.clipWithInteractionOverride, which names the side of the full block and leaves the point where it is
    public static boolean hasSidesOfFullBlock(PossibleBlock block) {
        return block instanceof PossibleBlock.Certain(BlockState state)
                && FULL_INTERACTION_SHAPES.contains(state.type());
    }

    public static boolean isKnown(PossibleBlock block) {
        return switch (block) {
            case PossibleBlock.Certain(BlockState state) -> isKnown(state);
            case PossibleBlock.Either(BlockState first, BlockState second) -> isKnown(first) && isKnown(second);
            case PossibleBlock.Unknown unknown -> unknown.outlineKnown();
        };
    }

    public static boolean certainlyEmpty(PossibleBlock block) {
        return block instanceof PossibleBlock.Unknown unknown
                ? unknown.withoutOutline()
                : block.matches(BlockOutline::isEmpty).isTrue();
    }

    public double nearest(Ray ray, int eye, PossibleBlock block, int x, int y, int z) {
        double nearest = Ray.NO_HIT;
        boxes.start(block, x, y, z);
        while (boxes.next()) {
            nearest = Math.min(nearest, ray.nearest(eye, boxes.box(), boxes.overhang()));
        }
        return nearest;
    }

    public double minDistance(Ray ray, PossibleBlock block, int x, int y, int z) {
        double nearest = Ray.NO_HIT;
        boxes.start(block, x, y, z);
        while (boxes.next()) {
            nearest = Math.min(nearest, ray.eyes().minDistance(boxes.box().inflate(boxes.overhang())));
        }
        return nearest;
    }

    public double distanceToFace(PossibleBlock block, int x, int y, int z, Direction face, Vector3f point) {
        double nearest = Ray.NO_HIT;
        boxes.start(block, x, y, z);
        while (boxes.next()) {
            nearest = Math.min(
                    nearest,
                    distanceToFace(
                            boxes.box(), face, x + (double) point.x(), y + (double) point.y(), z + (double) point.z()));
        }
        return nearest;
    }

    public boolean mayHitFace(Ray ray, int eye, PossibleBlock block, int x, int y, int z, Direction face) {
        startSides(block, x, y, z);
        while (boxes.next()) {
            if (ray.mayHitFace(eye, boxes.box(), face)) {
                return true;
            }
        }
        return false;
    }

    public boolean maySeeFace(Ray ray, PossibleBlock block, int x, int y, int z, Direction face) {
        startSides(block, x, y, z);
        while (boxes.next()) {
            if (ray.eyes().maySeeFace(boxes.box(), face)) {
                return true;
            }
        }
        return false;
    }

    private void startSides(PossibleBlock block, int x, int y, int z) {
        if (hasSidesOfFullBlock(block)) {
            boxes.start(Shape.FULL_BLOCK, x, y, z);
        } else {
            boxes.start(block, x, y, z);
        }
    }

    public double certainDistance(Ray ray, int eye, BlockState state, int x, int y, int z) {
        boxes.start(state, x, y, z);
        return certainDistance(ray, eye);
    }

    public double certainDistance(Ray ray, int eye, Shape shape, int x, int y, int z) {
        boxes.start(shape, x, y, z);
        return certainDistance(ray, eye);
    }

    private double certainDistance(Ray ray, int eye) {
        double nearest = Ray.NO_HIT;
        while (boxes.next()) {
            nearest = Math.min(nearest, ray.certainBlockDistance(eye, boxes.box()));
        }
        return nearest;
    }

    private static boolean isKnown(BlockState state) {
        return state.outlineShape() != null;
    }

    private static boolean isEmpty(BlockState state) {
        Shape shape = state.outlineShape();
        return shape != null && shape.isEmpty();
    }

    private static double distanceToFace(PossiblePosition box, Direction face, double x, double y, double z) {
        double distanceX = Math.max(0.0, Math.max(box.minX() - x, x - box.maxX()));
        double distanceY = Math.max(0.0, Math.max(box.minY() - y, y - box.maxY()));
        double distanceZ = Math.max(0.0, Math.max(box.minZ() - z, z - box.maxZ()));
        double faceDistance = switch (face) {
            case WEST -> Math.abs(box.minX() - x);
            case EAST -> Math.abs(box.maxX() - x);
            case DOWN -> Math.abs(box.minY() - y);
            case UP -> Math.abs(box.maxY() - y);
            case NORTH -> Math.abs(box.minZ() - z);
            case SOUTH -> Math.abs(box.maxZ() - z);
        };
        return Math.max(faceDistance, Math.max(distanceX, Math.max(distanceY, distanceZ)));
    }
}
