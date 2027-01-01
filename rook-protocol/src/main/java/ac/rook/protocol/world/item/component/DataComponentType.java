/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component;

import ac.rook.protocol.registry.Identifier;

@SuppressWarnings("UnusedTypeParameter")
public final class DataComponentType<T> implements DataComponents {
    private final Identifier identifier;

    DataComponentType(Identifier identifier) {
        this.identifier = identifier;
    }

    public Identifier identifier() {
        return identifier;
    }

    @Override
    public String toString() {
        return identifier.toString();
    }
}
