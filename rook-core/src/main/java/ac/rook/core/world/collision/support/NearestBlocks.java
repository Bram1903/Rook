/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.support;

import ac.rook.core.math.MutableBox;
import ac.rook.protocol.geometry.position.BlockPosition;

import java.util.ArrayList;
import java.util.List;

final class NearestBlocks {

    private final List<BlockPosition> blocks = new ArrayList<>();
    private final List<BlockPosition> certain = new ArrayList<>();

    void clear() {
        blocks.clear();
        certain.clear();
    }

    void add(int x, int y, int z, boolean certain) {
        BlockPosition block = new BlockPosition(x, y, z);
        blocks.add(block);
        if (certain) {
            this.certain.add(block);
        }
    }

    boolean collect(MutableBox position, SupportingBlocks into) {
        for (int index = 0; index < blocks.size(); index++) {
            BlockPosition block = blocks.get(index);
            if (mayBeNearest(block, position)) {
                into.add(block.x(), block.z());
            }
        }
        return !certain.isEmpty();
    }

    private boolean mayBeNearest(BlockPosition block, MutableBox position) {
        boolean point = position.minX() == position.maxX()
                && position.minY() == position.maxY()
                && position.minZ() == position.maxZ();
        for (int index = 0; index < certain.size(); index++) {
            BlockPosition other = certain.get(index);
            double farther = minDistance(block, other, position, block) - minDistance(block, other, position, other);
            if (farther > 0.0 || farther == 0.0 && point && compare(block, other) < 0) {
                return false;
            }
        }
        return true;
    }

    // Vec3i.distToCenterSqr of one of the two, from where the first is nearest compared to the second
    private static double minDistance(
            BlockPosition block, BlockPosition other, MutableBox position, BlockPosition measured) {
        double x = measured.x() + 0.5 - (block.x() > other.x() ? position.maxX() : position.minX());
        double y = measured.y() + 0.5 - (block.y() > other.y() ? position.maxY() : position.minY());
        double z = measured.z() + 0.5 - (block.z() > other.z() ? position.maxZ() : position.minZ());
        return x * x + y * y + z * z;
    }

    // Vec3i.compareTo, by which findSupportingBlock takes one of two that are as near
    private static int compare(BlockPosition block, BlockPosition other) {
        if (block.y() != other.y()) {
            return block.y() - other.y();
        }
        return block.z() != other.z() ? block.z() - other.z() : block.x() - other.x();
    }
}
