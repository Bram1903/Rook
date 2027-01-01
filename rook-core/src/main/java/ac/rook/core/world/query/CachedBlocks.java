/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.query;

import ac.rook.core.math.BlockRange;
import ac.rook.core.state.TriState;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.chunk.Section;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

public final class CachedBlocks {

    static final int EVERY_KIND = -1;
    private static final int NOT_CERTAIN = 1 << 31;
    private static final int MAX_BLOCKS = 512;
    private static final int OUTSIDE = -1;

    private final int[] kinds = new int[MAX_BLOCKS];
    private final int[] stateIds = new int[MAX_BLOCKS];
    private final @Nullable PossibleBlock[] blocks = new PossibleBlock[MAX_BLOCKS];
    private int allKinds;
    private int minX;
    private int minY;
    private int minZ;
    private int sizeX;
    private int sizeY;
    private int sizeZ;

    boolean start(BlockRange range) {
        clear();
        if (range.size() > MAX_BLOCKS) {
            return false;
        }
        minX = range.minX();
        minY = range.minY();
        minZ = range.minZ();
        sizeX = range.maxX() - minX + 1;
        sizeY = range.maxY() - minY + 1;
        sizeZ = range.maxZ() - minZ + 1;
        allKinds = 0;
        Arrays.fill(kinds, 0, (int) range.size(), 0);
        Arrays.fill(stateIds, 0, (int) range.size(), Section.UNKNOWN);
        Arrays.fill(blocks, 0, (int) range.size(), null);
        return true;
    }

    void clear() {
        sizeX = 0;
    }

    void putCertain(int x, int y, int z, int stateId, int kinds) {
        int index = indexOf(x, y, z);
        this.kinds[index] = kinds & ~NOT_CERTAIN;
        stateIds[index] = stateId;
        allKinds |= kinds;
    }

    void putPossible(int x, int y, int z, int kinds) {
        this.kinds[indexOf(x, y, z)] = kinds | NOT_CERTAIN;
        allKinds |= kinds;
    }

    boolean covers(BlockRange range) {
        return indexOf(range.minX(), range.minY(), range.minZ()) != OUTSIDE
                && indexOf(range.maxX(), range.maxY(), range.maxZ()) != OUTSIDE;
    }

    TriState containsAny(int searchedKinds, BlockRange range) {
        if ((allKinds & searchedKinds) == 0) {
            return TriState.FALSE;
        }
        boolean unknown = false;
        int width = range.maxX() - range.minX();
        for (int y = range.minY(); y <= range.maxY(); y++) {
            for (int z = range.minZ(); z <= range.maxZ(); z++) {
                int row = indexOf(range.minX(), y, z);
                TriState found = rowContainsAny(searchedKinds, row, row + width);
                if (found.isTrue()) {
                    return TriState.TRUE;
                }
                unknown |= found.isUnknown();
            }
        }
        return unknown ? TriState.UNKNOWN : TriState.FALSE;
    }

    private TriState rowContainsAny(int searchedKinds, int first, int last) {
        boolean unknown = false;
        for (int index = first; index <= last; index++) {
            int found = kinds[index];
            if ((found & searchedKinds) != 0) {
                if ((found & NOT_CERTAIN) == 0) {
                    return TriState.TRUE;
                }
                unknown = true;
            }
        }
        return unknown ? TriState.UNKNOWN : TriState.FALSE;
    }

    public @Nullable PossibleBlock block(int x, int y, int z, BlockKinds blockKinds) {
        int index = indexOf(x, y, z);
        if (index == OUTSIDE) {
            return null;
        }
        int stateId = stateIds[index];
        return stateId == Section.UNKNOWN ? blocks[index] : blockKinds.certain(stateId);
    }

    public void put(int x, int y, int z, PossibleBlock block) {
        int index = indexOf(x, y, z);
        if (index != OUTSIDE) {
            blocks[index] = block;
        }
    }

    private int indexOf(int x, int y, int z) {
        int column = x - minX;
        int row = y - minY;
        int depth = z - minZ;
        boolean inside = column >= 0 && column < sizeX && row >= 0 && row < sizeY && depth >= 0 && depth < sizeZ;
        return inside ? (row * sizeZ + depth) * sizeX + column : OUTSIDE;
    }
}
