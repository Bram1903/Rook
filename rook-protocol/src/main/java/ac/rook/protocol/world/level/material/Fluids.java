/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.material;

import ac.rook.protocol.registry.Identifier;

interface Fluids {
    Fluid EMPTY = of("empty");
    Fluid FLOWING_WATER = of("flowing_water");
    Fluid LAVA = of("lava");
    Fluid WATER = of("water");

    private static Fluid of(String identifier) {
        return new Fluid(Identifier.parse(identifier));
    }
}
