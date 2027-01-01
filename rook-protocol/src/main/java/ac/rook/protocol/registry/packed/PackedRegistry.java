/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.packed;

import ac.rook.protocol.registry.Identifier;

import java.util.List;

public record PackedRegistry(Identifier registry, List<PackedRegistryEntry> entries) {

    public PackedRegistry {
        entries = List.copyOf(entries);
    }
}
