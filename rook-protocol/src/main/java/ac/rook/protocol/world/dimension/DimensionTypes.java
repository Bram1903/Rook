/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.dimension;

import ac.rook.protocol.registry.Identifier;

interface DimensionTypes {
    DimensionType OVERWORLD = of("overworld");
    DimensionType THE_END = of("the_end");
    DimensionType THE_NETHER = of("the_nether");

    private static DimensionType of(String identifier) {
        return new DimensionType(Identifier.parse(identifier));
    }
}
