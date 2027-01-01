/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.column;

import ac.rook.protocol.world.dimension.DimensionTypeDefinition;

public final class ColumnHeight {
    private static final int SECTION_BITS = 4;

    public int sections(DimensionTypeDefinition dimension) {
        int lowest = dimension.minY() >> SECTION_BITS;
        int highest = ((dimension.minY() + dimension.height() - 1) >> SECTION_BITS) + 1;
        return Math.max(highest - lowest, 0);
    }
}
