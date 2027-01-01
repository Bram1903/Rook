/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.dimension;

import ac.rook.protocol.registry.Identifier;

interface Dimensions {
    Dimension OVERWORLD = of("overworld");
    Dimension THE_NETHER = of("the_nether");
    Dimension THE_END = of("the_end");

    private static Dimension of(String path) {
        return new Dimension(Identifier.withDefaultNamespace(path));
    }
}
