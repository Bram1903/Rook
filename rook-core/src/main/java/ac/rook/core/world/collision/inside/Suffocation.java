/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.inside;

import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.release.Protocol;

import java.util.Set;

// LocalPlayer.aiStep, which pushes each corner of the player out of the block it is in
public final class Suffocation {

    private static final double CORNER = 0.35; // LocalPlayer.aiStep, getBbWidth() * 0.35
    private static final double INSIDE = 1.0E-7; // LocalPlayer.suffocatesAt
    private static final Set<Direction> SIDES =
            Set.of(Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH);

    private final PacketWorld world;
    private final SuffocatingBlocks blocks;
    private final MutableBox largest = MutableBox.empty();
    private final MutableBox smallest = MutableBox.empty();
    private boolean ownPlacements;

    public Suffocation(PacketWorld world, Protocol protocol) {
        this.world = world;
        this.blocks = new SuffocatingBlocks(protocol);
    }

    public boolean mayTouchSolid(MutableBox box) {
        return world.query()
                .box(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())
                .containsAnySolid()
                .result()
                .canBeTrue();
    }

    // the player is width wide, anywhere in box
    public void findSides(MutableBox box, double width, boolean ownPlacements, Set<Direction> into) {
        into.clear();
        this.ownPlacements = ownPlacements;
        largest.set(box);
        double offset = width / 2.0 - width * CORNER - SentPosition.THRESHOLD;
        if (BlockArea.tooLarge(box) || mayBeInside(offset)) {
            into.addAll(SIDES);
        }
    }

    // the player fills certain at least, and box at most, which are as wide as it is
    public void findClosestSides(MutableBox box, MutableBox certain, boolean ownPlacements, Set<Direction> into) {
        into.clear();
        if (BlockArea.tooLarge(box)) {
            into.addAll(SIDES);
            return;
        }
        this.ownPlacements = ownPlacements;
        largest.set(box);
        smallest.set(certain);
        double offsetX = (box.maxX() - box.minX()) * CORNER;
        double offsetZ = (box.maxZ() - box.minZ()) * CORNER;
        addSides(box.centerX() - offsetX, box.centerZ() - offsetZ, into);
        addSides(box.centerX() - offsetX, box.centerZ() + offsetZ, into);
        addSides(box.centerX() + offsetX, box.centerZ() - offsetZ, into);
        addSides(box.centerX() + offsetX, box.centerZ() + offsetZ, into);
    }

    private boolean mayBeInside(double offset) {
        int lastX = BlockPosition.floor(largest.maxX() - offset);
        int lastZ = BlockPosition.floor(largest.maxZ() - offset);
        for (int x = BlockPosition.floor(largest.minX() + offset); x <= lastX; x++) {
            for (int z = BlockPosition.floor(largest.minZ() + offset); z <= lastZ; z++) {
                if (maySuffocate(x, z)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void addSides(double cornerX, double cornerZ, Set<Direction> into) {
        int lastX = BlockPosition.floor(cornerX + SentPosition.THRESHOLD);
        int lastZ = BlockPosition.floor(cornerZ + SentPosition.THRESHOLD);
        for (int x = BlockPosition.floor(cornerX - SentPosition.THRESHOLD); x <= lastX; x++) {
            for (int z = BlockPosition.floor(cornerZ - SentPosition.THRESHOLD); z <= lastZ; z++) {
                if (maySuffocate(x, z)) {
                    addClosest(x, z, cornerX - x, cornerZ - z, into);
                }
            }
        }
    }

    // LocalPlayer.moveTowardsClosestSpace
    private void addClosest(int x, int z, double insideX, double insideZ, Set<Direction> into) {
        double closest = Double.POSITIVE_INFINITY;
        for (Direction side : SIDES) {
            if (!maySuffocate(x + side.stepX(), z + side.stepZ())) {
                closest = Math.min(closest, distance(side, insideX, insideZ));
            }
        }
        for (Direction side : SIDES) {
            if (distance(side, insideX, insideZ) <= closest + 2.0 * SentPosition.THRESHOLD
                    && !certainlySuffocates(x + side.stepX(), z + side.stepZ())) {
                into.add(side);
            }
        }
    }

    private static double distance(Direction side, double insideX, double insideZ) {
        double along = side.axis() == Axis.X ? insideX : insideZ;
        return side.stepX() + side.stepZ() > 0 ? 1.0 - along : along;
    }

    private boolean maySuffocate(int x, int z) {
        double feet = largest.minY() + INSIDE;
        for (int y = BlockPosition.floor(feet); y < largest.maxY() - INSIDE; y++) {
            double top =
                    SuffocatingBlocks.maxTop(ownPlacements ? world.block(x, y, z) : world.unpredictedBlock(x, y, z));
            if (top > 0.0 && y + top > feet) {
                return true;
            }
        }
        return false;
    }

    private boolean certainlySuffocates(int x, int z) {
        double feet = smallest.minY() + INSIDE;
        for (int y = BlockPosition.floor(feet); y < smallest.maxY() - INSIDE; y++) {
            double top = Math.min(
                    blocks.minTop(world, world.block(x, y, z)), blocks.minTop(world, world.unpredictedBlock(x, y, z)));
            if (top > 0.0 && y + top > feet) {
                return true;
            }
        }
        return false;
    }
}
