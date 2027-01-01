/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.definition;

import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;

@SuppressWarnings("UnusedTypeParameter")
public final class DefinitionKey<E extends RegistryEntry, D> {
    private final RegistryKey<E> registry;

    DefinitionKey(RegistryKey<E> registry) {
        this.registry = registry;
    }

    public RegistryKey<E> registry() {
        return registry;
    }

    @Override
    public String toString() {
        return "DefinitionKey[" + registry + "]";
    }
}
