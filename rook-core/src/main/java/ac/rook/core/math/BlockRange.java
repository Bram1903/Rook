/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.math;

import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import lombok.Getter;

@Getter
public final class BlockRange {

    private int minX;
    private int minY;
    private int minZ;
    private int maxX;
    private int maxY;
    private int maxZ;
    private int x;
    private int y;
    private int z;

    public BlockRange set(AxisAlignedBox box) {
        return set(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
    }

    public BlockRange set(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        this.minX = BlockPosition.floor(minX);
        this.minY = BlockPosition.floor(minY);
        this.minZ = BlockPosition.floor(minZ);
        this.maxX = BlockPosition.floor(maxX);
        this.maxY = BlockPosition.floor(maxY);
        this.maxZ = BlockPosition.floor(maxZ);
        return reset();
    }

    public BlockRange clear() {
        return set(1.0, 1.0, 1.0, 0.0, 0.0, 0.0);
    }

    private BlockRange reset() {
        x = minX;
        y = minY;
        z = minZ - 1;
        return this;
    }

    // FenceBlock and WallBlock collide up to half a block into the one above
    public BlockRange withBlocksBelow() {
        minY--;
        return reset();
    }

    public BlockRange withinChunk(BlockRange other, int chunkX, int chunkZ) {
        minX = Math.max(other.minX, chunkX << 4);
        minY = other.minY;
        minZ = Math.max(other.minZ, chunkZ << 4);
        maxX = Math.min(other.maxX, chunkX << 4 | 15);
        maxY = other.maxY;
        maxZ = Math.min(other.maxZ, chunkZ << 4 | 15);
        return reset();
    }

    public BlockRange withinSection(BlockRange other, int sectionY) {
        minX = other.minX;
        minY = Math.max(other.minY, sectionY << 4);
        minZ = other.minZ;
        maxX = other.maxX;
        maxY = Math.min(other.maxY, sectionY << 4 | 15);
        maxZ = other.maxZ;
        return reset();
    }

    public long size() {
        return (maxX - minX + 1L) * (maxY - minY + 1L) * (maxZ - minZ + 1L);
    }

    public boolean next() {
        if (z < maxZ) {
            z++;
            return true;
        }
        z = minZ;
        if (y < maxY) {
            y++;
            return true;
        }
        y = minY;
        return x++ < maxX;
    }

    public boolean contains(int x, int y, int z) {
        return minX <= x && x <= maxX && minY <= y && y <= maxY && minZ <= z && z <= maxZ;
    }
}
