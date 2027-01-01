/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.damage;

import ac.rook.protocol.registry.Identifier;

interface DamageTypes {
    DamageType GENERIC = of("generic");

    private static DamageType of(String identifier) {
        return new DamageType(Identifier.parse(identifier));
    }
}
